package io.github.nexalloy.kveld9.morphe.capcut

import android.content.Context
import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.getObjectFieldOrNull
import io.github.nexalloy.patch
import java.util.Collections
import java.util.UUID

private const val EFFECTS_PREFS_FILE = "morphe_capcut_effects"
private const val EFFECTS_PREFS_KEY = "effect_device_id"

private fun getOrCreateEffectDeviceId(context: Context): String {
    val prefs = context.getSharedPreferences(EFFECTS_PREFS_FILE, Context.MODE_PRIVATE)
    val existing = prefs.getString(EFFECTS_PREFS_KEY, null)
    if (!existing.isNullOrEmpty()) return existing
    val created = UUID.randomUUID().toString()
    prefs.edit().putString(EFFECTS_PREFS_KEY, created).apply()
    return created
}

val BypassEffectsRegion = patch(
    name = "Bypass Effects Region Restriction",
    description = "Spoofs the effect platform to windows and assigns a stable per-install device ID to restore region-blocked effects and transitions.",
) {
    runCatching {
        EffectBuilderPlatformFingerprint.hookMethod {
            before { param ->
                param.args[0] = "windows"
            }
        }
    }

    runCatching {
        EffectBuilderDeviceIdFingerprint.hookMethod {
            before { param ->
                val ctx = (param.thisObject?.getObjectFieldOrNull("context") as? Context) ?: appContext
                param.args[0] = getOrCreateEffectDeviceId(ctx)
            }
        }
    }

    runCatching {
        EffectConfigSetDeviceIdFingerprint.hookMethod {
            before { param ->
                val internalId = param.thisObject
                    ?.getObjectFieldOrNull("mEffectConfig")
                    ?.getObjectFieldOrNull("e") as? String
                param.args[0] = internalId?.takeIf { it.isNotEmpty() }
                    ?: getOrCreateEffectDeviceId(appContext)
            }
        }
    }
}

val BypassGeoBlock = patch(
    name = "Bypass GeoBlock Region Restriction",
    description = "Forces CapCut GeoBlock config lists (cert, dock, entrance, page, scheme) to empty lists so region-blocked surfaces stay accessible.",
) {
    val returnEmpty = XC_MethodReplacement.returnConstant(Collections.emptyList<Any>())

    listOf(
        GeoBlockGetCertBlocksFingerprint,
        GeoBlockGetDockBlocksFingerprint,
        GeoBlockGetEntranceBlocksFingerprint,
        GeoBlockGetPageBlocksFingerprint,
        GeoBlockGetSchemeBlocksFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnEmpty) }
    }
}

val VpnProxyCompatibility = patch(
    name = "VPN & Proxy Compatibility",
    description = "Disables CapCut VPN and Wi-Fi proxy detection probes so effects and tools keep working over a VPN or proxy.",
) {
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    runCatching {
        ::networkUtilsVpnMethod.hookMethod(returnFalse)
    }

    listOf(
        DeviceUtilsWifiProxyFingerprint,
        ChromiumCheckVpnFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }
}
