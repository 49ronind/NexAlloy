package io.github.nexalloy.hxreborn.morphe.terabox

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.patch
import io.github.nexalloy.scopedHook
import java.lang.reflect.Modifier

private const val PRIVILEGE_AD_FREE = 4
private const val PREMIUM_PLUS_LEVEL = 2
private const val MAX_PLAYBACK_SPEED = 3.0
private const val NOT_A_MEMBER = "0"
private const val ORIGINAL_RESOLUTION = 0

private const val RESOLUTION_TYPE = "resolution_type"
private const val REMOTE_URL = "remote_url"
private const val LOCAL_URL = "local_url"
private const val FILE_NAME = "file_name"

val HideAds = patch(
    name = "Hide ads",
    description = "Removes feed, banner, video, interstitial, and app-open ads while preserving rewarded ads.",
) {
    runCatching {
        HasPrivilegeFingerprint.hookMethod {
            before { param ->
                if (param.args.getOrNull(0) == PRIVILEGE_AD_FREE) {
                    param.result = true
                }
            }
        }
    }
}

val HideVideoRecommendations = patch(
    name = "Hide video recommendations",
    description = "Removes recommended videos displayed below the player.",
) {
    runCatching {
        ::videoRecommendationsMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }
}

val FixTransfersOverVpn = patch(
    name = "Fix transfers over VPN",
    description = "Allows uploads, downloads, and shared-link saves while connected through a VPN.",
) {
    runCatching {
        NetworkConnectedFingerprint.hookMethod {
            after { param ->
                if (param.result == true) return@after
                val ctx = (param.args.getOrNull(0) as? Context)?.applicationContext ?: return@after
                val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return@after
                val active = cm.activeNetwork ?: return@after
                val caps = cm.getNetworkCapabilities(active) ?: return@after
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                    param.result = true
                }
            }
        }
    }
}

val UnlockPremium = patch(
    name = "Unlock Premium Plus",
    description = "Unlocks client-side VIP gates, 3x speed, upload switch, and high-resolution selector while reporting real membership to API/downloads (cloud quota and HD proxy remain server-gated).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val returnLevel = XC_MethodReplacement.returnConstant(PREMIUM_PLUS_LEVEL)

    // Capture real backing fields on VipInfo so server-facing checks never see spoofed values.
    val serverIsVipField = runCatching { ::vipInfoServerIsVipField.field.apply { isAccessible = true } }.getOrNull()
    val serverVipLevelField = runCatching { ::vipInfoServerVipLevelField.field.apply { isAccessible = true } }.getOrNull()
    val currentVipInfoMethod = runCatching { CurrentVipInfoFingerprint.method }.getOrNull()
    val vipManagerInstance = currentVipInfoMethod?.declaringClass?.let { cls ->
        runCatching {
            cls.declaredFields.singleOrNull {
                Modifier.isStatic(it.modifiers) && it.type == cls
            }?.apply { isAccessible = true }?.get(null)
        }.getOrNull()
    }

    fun currentServerVipInfo(): Any? = runCatching {
        val manager = vipManagerInstance ?: return@runCatching null
        currentVipInfoMethod?.invoke(manager)
    }.getOrNull()

    fun isRealServerVip(vipInfo: Any?): Boolean = runCatching {
        vipInfo != null && serverIsVipField?.getBoolean(vipInfo) == true
    }.getOrDefault(false)

    fun realServerVipLevel(vipInfo: Any?): Int = runCatching {
        if (vipInfo == null) 0 else serverVipLevelField?.getInt(vipInfo) ?: 0
    }.getOrDefault(0)

    // 1. Client-side VIP gates
    listOf(
        VipInfoIsVipFingerprint,
        NamedPrivilegeCheckFingerprint,
        HasPrivilegeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTrue) }
    }

    listOf(
        VipInfoLevelFingerprint,
        VipInfoIdentityFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnLevel) }
    }

    runCatching { VideoUploadPremiumSwitchFingerprint.hookMethod(returnFalse) }
    runCatching {
        PlaybackSpeedFreeLimitFingerprint.hookMethod(XC_MethodReplacement.returnConstant(MAX_PLAYBACK_SPEED))
    }
    runCatching {
        PremiumResolutionThresholdFingerprint.hookMethod(XC_MethodReplacement.returnConstant(Int.MAX_VALUE))
    }

    // 2. Preserve real membership status on server-facing requests & downloads
    runCatching {
        ReportedVipStatusFingerprint.hookMethod {
            before { param ->
                param.result = isRealServerVip(currentServerVipInfo())
            }
        }
    }

    runCatching {
        ::reportedVipTypeMethod.hookMethod {
            before { param ->
                val info = currentServerVipInfo()
                param.result = if (isRealServerVip(info)) {
                    realServerVipLevel(info).toString()
                } else {
                    NOT_A_MEMBER
                }
            }
        }
    }

    runCatching {
        PlayerDownloadResolutionChoiceFingerprint.hookMethod {
            before { param ->
                if (!isRealServerVip(currentServerVipInfo()) && param.args.isNotEmpty()) {
                    param.args[0] = ORIGINAL_RESOLUTION
                }
            }
        }
    }

    runCatching {
        FileDownloadResolutionChoiceFingerprint.hookMethod {
            after { param ->
                if (!isRealServerVip(currentServerVipInfo())) {
                    param.result = ORIGINAL_RESOLUTION
                }
            }
        }
    }

    runCatching {
        val withValues = ContentProviderOperation.Builder::class.java.getMethod(
            "withValues",
            ContentValues::class.java,
        )
        TransferRetryResolutionFingerprint.hookMethod(
            scopedHook(withValues) {
                before { param ->
                    val task = param.args.getOrNull(0) as? ContentValues ?: return@before
                    if (isRealServerVip(currentServerVipInfo())) return@before
                    val resolution = task.getAsInteger(RESOLUTION_TYPE) ?: return@before
                    if (resolution == ORIGINAL_RESOLUTION) return@before
                    val remoteUrl = task.getAsString(REMOTE_URL) ?: return@before
                    val localUrl = task.getAsString(LOCAL_URL) ?: return@before
                    val fileName = remoteUrl.substringAfterLast('/')
                    val localDir = localUrl.substringBeforeLast('/')
                    task.put(RESOLUTION_TYPE, ORIGINAL_RESOLUTION)
                    task.put(FILE_NAME, fileName)
                    task.put(LOCAL_URL, "$localDir/$fileName")
                }
            },
        )
    }
}
