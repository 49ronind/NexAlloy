package io.github.nexalloy.rushiranpise.morphe.dramabox.ad

import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.patch

val AdRemoval = patch(
    name = "Remove ads",
    description = "Disables DramaBox splash, interstitial, banner, rewarded, and native ads across AdUserContext, IAdService, AdFallbackProvider, WebADBean, and mediation SDKs (v7.3.0+).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val returnNull = XC_MethodReplacement.returnConstant(null)

    runCatching {
        AdUserContextIsVipFingerprint.hookMethod(returnTrue)
    }

    listOf(
        AdUserContextIsLoadingAllowedFingerprint,
        InterstitialAlbumAllowsAdsFingerprint,
        WebAdBeanIsShowRewardedFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }

    runCatching {
        WebAdBeanSetShowRewardedFingerprint.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }

    runCatching {
        ::adServiceBooleanDisableMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnFalse) }
        }
    }

    runCatching {
        ::adServiceAcquireNativeMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnNull) }
        }
    }

    runCatching {
        ::adFallbackCanShowMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnFalse) }
        }
    }

    runCatching {
        ::adFallbackShowAdMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    runCatching {
        ::adSdkStubVoidMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }
}
