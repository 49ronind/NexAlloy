package io.github.nexalloy.heval99.morphe.truecaller

import android.app.Activity
import android.os.Bundle
import android.view.View
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedHelpers
import io.github.nexalloy.patch
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

internal object TruecallerRuntimeState {
    val featureToggleOverrides = ConcurrentHashMap<String, Boolean>()
    val forcedBooleanPrefs = ConcurrentHashMap<String, Boolean>()
    val defaultBooleanPrefs = ConcurrentHashMap<String, Boolean>()
}

internal fun resolveTargetUnit(classLoader: ClassLoader): Any? = runCatching {
    val unitClass = classLoader.loadClass("kotlin.Unit")
    unitClass.declaredFields.firstOrNull {
        Modifier.isStatic(it.modifiers) && it.type == unitClass
    }?.apply { isAccessible = true }?.get(null)
}.getOrNull()

private val SERVER_BACKED_FEATURES = setOf("CALL_ASSISTANT", "FAMILY_SHARING")

val EnablePremium = patch(
    name = "Enable Premium",
    description = "Unlocks Truecaller Gold/Premium client-side features, blocks subscription-expired resets, and prevents Premium tab Entitled crash.",
) {
    val goldTier = runCatching {
        classLoader.loadClass(PREMIUM_TIER_CLASS).getField("GOLD").get(null)
    }.getOrNull()

    val inPremiumTabChooserDepth = ThreadLocal.withInitial { 0 }

    // 1. Stored tier -> GOLD
    if (goldTier != null) {
        runCatching {
            ::premiumTierMethod.hookMethod(XC_MethodReplacement.returnConstant(goldTier))
        }
    }

    // 8. Scope guard around Premium tab screen state chooser so it renders Paywall instead of
    // crashing in Entitled view model when server returns FREE subscription data.
    runCatching {
        ::premiumTabScreenStateMethod.hookMethod {
            before {
                inPremiumTabChooserDepth.set((inPremiumTabChooserDepth.get() ?: 0) + 1)
            }
            after {
                val next = ((inPremiumTabChooserDepth.get() ?: 0) - 1).coerceAtLeast(0)
                if (next == 0) inPremiumTabChooserDepth.remove() else inPremiumTabChooserDepth.set(next)
            }
        }
    }

    // 2. Stored isPremium -> true (except inside the Premium tab state chooser)
    runCatching {
        ::isPremiumMethod.hookMethod {
            before { param ->
                param.result = (inPremiumTabChooserDepth.get() ?: 0) == 0
            }
        }
    }

    // 3. Every availableFeatures status check reports INCLUDED
    runCatching {
        ::featureStatusIncludedMethod.hookMethod(XC_MethodReplacement.returnConstant(true))
    }

    // 4. isFeatureAvailable(feature, refresh): true except server-backed features
    runCatching {
        ::featureAvailableMethod.hookMethod {
            before { param ->
                val featureName = (param.args.getOrNull(0) as? Enum<*>)?.name
                param.result = featureName !in SERVER_BACKED_FEATURES
            }
        }
    }

    // 5. PremiumState(isPremium, tier, ...) constructor arg mutation
    if (goldTier != null) {
        runCatching {
            ::premiumStateConstructor.hookMethod {
                before { param ->
                    if (param.args.size >= 2) {
                        param.args[0] = true
                        param.args[1] = goldTier
                    }
                }
            }
        }
    }

    // 6. SubscriptionStatusNotificationWorker.doWork -> immediate ListenableWorker.Result
    runCatching {
        val resultCtor = ::workResultNoArgConstructor.constructor.apply {
            isAccessible = true
        }
        ::subscriptionStatusWorkerDoWork.hookMethod {
            before { param ->
                param.result = resultCtor.newInstance()
            }
        }
    }

    // 7. Premium status sync writer -> return target app's kotlin.Unit before server FREE state overwrites local settings
    runCatching {
        val targetUnit = resolveTargetUnit(classLoader)
        if (targetUnit != null) {
            ::premiumStatusWriterMethod.hookMethod(XC_MethodReplacement.returnConstant(targetUnit))
        }
    }
}

val DisableAds = patch(
    name = "Disable Ads",
    description = "Removes banner, native, interstitial, app-open, and Ads V2 placements across Truecaller.",
) {
    // 1. Banner & native ad bind methods -> GONE + skip binding
    runCatching {
        ::adViewBindMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        (param.thisObject as? View)?.visibility = View.GONE
                        param.result = null
                    }
                }
            }
        }
    }

    // 2. Interstitial ads gate -> false
    runCatching {
        ::interstitialAdsEnabledMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
    }

    // 3. App-open ad loading activity -> finish immediately after super.onCreate
    runCatching {
        XposedHelpers.findAndHookMethod(
            AD_APP_OPENING_ACTIVITY_CLASS,
            classLoader,
            "onCreate",
            Bundle::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    (param.thisObject as? Activity)?.finish()
                }
            }
        )
    }

    // 4. Ads V2 Compose placement check (suspend -> boxed Boolean.FALSE)
    runCatching {
        ::adsV2PlacementEnabledMethod.hookMethod(
            XC_MethodReplacement.returnConstant(java.lang.Boolean.FALSE)
        )
    }

    // 5. Master AdsAvailability.shouldShowAds() -> false
    runCatching {
        ::adsAllowedMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
    }

    // 6. Ad feature toggles
    TruecallerRuntimeState.featureToggleOverrides["featureAdsOptimisationOnListView"] = true
    TruecallerRuntimeState.featureToggleOverrides["featureAdsRestrictCampaignProcessing"] = true
    TruecallerRuntimeState.featureToggleOverrides["featureConfigManagementSystem"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureEnableOfflineAds"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureAdsOnOfferHub"] = false
}
