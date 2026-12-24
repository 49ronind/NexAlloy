package io.github.nexalloy.kveld9.morphe.capcut

import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.patch

val UnlockPremium = patch(
    name = "Unlock Premium",
    description = "Unlocks local VIP gates and BusinessManager benefit checks (cloud-gated server assets still require server entitlement).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)

    listOf(
        SubscribeImplIsVipFingerprint,
        PayVipImplIsVipFingerprint,
        UserVipInfoIsVipUserFingerprint,
        UserVipInfoGetFlagFingerprint,
        UserDetailInfoIsVipUserFingerprint,
        UserDetailInfoGetFlagFingerprint,
        VipUserServiceImplIsVipFingerprint,
        SubscribeCloudImplIsVipFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTrue) }
    }

    runCatching {
        ::businessManagerVipGateMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }
}

val UnlockUltraHdExport = patch(
    name = "Unlock Ultra HD Export",
    description = "Forces CapCut Ultra HD / high-resolution export gates unlocked so 4K export options stay available on templates and regular edits.",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    runCatching {
        ::ultraHdExportGateMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }

    runCatching {
        val method = ::resolutionVipRequiredMethod.dexMethod
        method.hookMethod(returnFalse)
        XposedBridge.log(
            "NexAlloy: CapCut UnlockUltraHdExport hooked ${method.className}.${method.name}${method.methodSign} -> false",
        )
    }.onFailure {
        XposedBridge.log("NexAlloy: CapCut UnlockUltraHdExport skipped ResolutionBusinessFunction (${it.message})")
    }
}

val RemoveWatermark = patch(
    name = "Remove Watermark",
    description = "Forces watermark-removal gates unlocked and disables the default ending/outro clip.",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    runCatching {
        ::watermarkRemovalTrueMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }

    runCatching {
        ::watermarkDefaultFalseMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnFalse) }
        }
    }

    runCatching {
        EditConfigEndingFingerprint.hookMethod(returnFalse)
    }
}

val UnlockPremiumTemplates = patch(
    name = "Unlock Premium Templates",
    description = "Marks local premium template styles and paid export flags as available.",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    runCatching {
        ::cutSameTemplateTrueMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }

    runCatching {
        ::cutSameTemplateFalseMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnFalse) }
        }
    }
}
