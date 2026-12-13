package io.github.nexalloy.rushiranpise.morphe.dramabox.ad

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodListDirect
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.result.MethodData

object AdUserContextIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/storymatrix/drama/api/ad/config/AdUserContext;",
    name = "isVip",
    returnType = "Z",
    parameters = emptyList(),
)

object AdUserContextIsLoadingAllowedFingerprint : Fingerprint(
    definingClass = "Lcom/storymatrix/drama/api/ad/config/AdUserContext;",
    name = "isLoadingAllowed",
    returnType = "Z",
    parameters = emptyList(),
)

object InterstitialAlbumAllowsAdsFingerprint : Fingerprint(
    definingClass = "Lcom/storymatrix/drama/api/ad/InterstitialAdRequest;",
    name = "getAlbumAllowsAds",
    returnType = "Z",
    parameters = emptyList(),
)

object WebAdBeanIsShowRewardedFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/WebADBean;",
    name = "isShowAdRewardedPage",
    returnType = "Z",
    parameters = emptyList(),
)

object WebAdBeanSetShowRewardedFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/WebADBean;",
    name = "setShowAdRewardedPage",
    returnType = "V",
    parameters = listOf("Z"),
)

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

val adServiceBooleanDisableMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.ad.IAdService")
        }
    }.findMethod {
        matcher {
            returnType = "boolean"
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            it.name in setOf("isInterstitialEnabled", "hasConfiguredAd", "hasNativeAd")
    }
}

val adServiceAcquireNativeMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.ad.IAdService")
        }
    }.findMethod {
        matcher {
            name = "acquireNativeAd"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
}

val adFallbackCanShowMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.ad.AdFallbackProvider")
        }
    }.findMethod {
        matcher {
            name = "canShowAd"
            returnType = "boolean"
            paramTypes("java.lang.String")
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
}

val adFallbackShowAdMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.ad.AdFallbackProvider")
        }
    }.findMethod {
        matcher {
            name = "showAd"
            returnType = "void"
            paramTypes(
                listOf(
                    "android.app.Activity",
                    "com.storymatrix.drama.api.ad.AdRewardedCallback",
                ),
            )
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
}

private val AD_SDK_PACKAGES = listOf(
    "com.applovin.",
    "com.bytedance.sdk.openadsdk.",
    "com.bykv.",
    "com.facebook.ads.",
    "com.facebook.gamingservices.cloudgaming.",
    "com.google.ads.mediation.",
    "com.google.android.gms.ads.",
    "com.google.android.gms.internal.ads.",
    "com.vungle.ads.",
    "com.unity3d.services.ads.",
    "com.mbridge.",
    "com.ironsource.",
    "com.inmobi.",
    "com.moloco.",
    "com.bidmachine.",
    "io.bidmachine.",
    "com.tapjoy.",
    "com.fyber.",
    "com.digitalturbine.",
    "com.amazon.device.ads.",
    "com.bigo.",
    "sg.bigo.",
)

private val AD_SDK_LOAD_METHODS = setOf(
    "loadBannerAd",
    "loadInterstitialAd",
    "loadNativeAd",
    "loadNativeAdMapper",
    "loadRewardedAd",
    "loadAdViewAd",
)

private val AD_CALLBACK_METHODS = setOf(
    "onAdLoaded",
    "onNativeAdLoaded",
    "onBannerLoaded",
    "onUnityAdsAdLoaded",
    "adReceived",
)

/**
 * Matches concrete void ad-load, callback, and display methods across bundled
 * ad SDKs and mediation adapters (AppLovin, Pangle/ByteDance, Meta, AdMob/GAM,
 * Vungle, Unity, BidMachine, Fyber, InMobi, Mintegral).
 */
val adSdkStubVoidMethods = findMethodListDirect {
    val results = mutableListOf<MethodData>()

    for (callbackName in AD_CALLBACK_METHODS) {
        results += findMethod {
            matcher {
                name = callbackName
                returnType = "void"
            }
        }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    }

    results += findMethod {
        matcher {
            name = "showAd"
            returnType = "void"
            paramTypes(listOf("android.content.Context"))
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }

    for (loadName in AD_SDK_LOAD_METHODS) {
        results += findMethod {
            matcher {
                name = loadName
                returnType = "void"
            }
        }.filter { method ->
            (method.accessFlags and NON_CONCRETE_MASK) == 0 &&
                AD_SDK_PACKAGES.any { prefix -> method.className.startsWith(prefix) }
        }
    }

    results.distinctBy { it.descriptor }
}
