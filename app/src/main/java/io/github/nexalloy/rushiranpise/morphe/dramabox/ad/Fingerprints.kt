package io.github.nexalloy.rushiranpise.morphe.dramabox.ad

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodListDirect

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
    }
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
    }
}
