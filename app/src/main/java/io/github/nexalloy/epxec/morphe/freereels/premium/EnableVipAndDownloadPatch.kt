package io.github.nexalloy.epxec.morphe.freereels.premium

import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.patch
import java.lang.reflect.Modifier

val EnableVipAndDownload = patch(
    name = "Enable VIP and no-ads download",
    description = "Enables VIP features, allows downloading episodes without ads, and bypasses DNS adblock detection.",
) {
    runCatching {
        val method = ::freereelsVipMethod.dexMethod
        ::freereelsVipMethod.hookMethod {
            before { param ->
                param.result = true
            }
        }
        XposedBridge.log("NexAlloy: FreeReels VIP hooked ${method.className}->${method.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: FreeReels VIP failed (${it.message})")
    }

    runCatching {
        val ctor = FreereelsDownloadAdsFingerprint.dexMethod
        val vmClass = FreereelsDownloadAdsFingerprint.declaredClass
        val finalBoolFields = vmClass.declaredFields.filter {
            it.type == Boolean::class.javaPrimitiveType &&
                Modifier.isFinal(it.modifiers) &&
                !Modifier.isStatic(it.modifiers)
        }
        if (finalBoolFields.size != 1) {
            XposedBridge.log(
                "NexAlloy: FreeReels DownloadAds skipped (expected 1 final boolean field, found ${finalBoolFields.map { it.name }})"
            )
        } else {
            val interceptField = finalBoolFields.single().apply { isAccessible = true }
            FreereelsDownloadAdsFingerprint.hookMethod {
                after { param ->
                    runCatching {
                        interceptField.setBoolean(param.thisObject, false)
                    }
                }
            }
            XposedBridge.log(
                "NexAlloy: FreeReels DownloadAds hooked ${ctor.className}.<init> -> ${interceptField.name}=false"
            )
        }
    }.onFailure {
        XposedBridge.log("NexAlloy: FreeReels DownloadAds failed (${it.message})")
    }

    runCatching {
        val method = ::freereelsDnsBlockMethod.dexMethod
        ::freereelsDnsBlockMethod.hookMethod {
            before { param ->
                param.result = false
            }
        }
        XposedBridge.log("NexAlloy: FreeReels DNSBlock hooked ${method.className}->${method.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: FreeReels DNSBlock failed (${it.message})")
    }
}
