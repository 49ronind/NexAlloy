package io.github.nexalloy.heval99.morphe.truecaller

import android.content.Context
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedHelpers
import io.github.nexalloy.patch
import io.github.nexalloy.scopedHook

val HidePromotions = patch(
    name = "Hide Promotions",
    description = "Hides promo banners, referral gates, share/invite cards, Gold gift promos, and Who Viewed Me notification experiments.",
) {
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    // 1. Promo & notification feature toggles
    TruecallerRuntimeState.featureToggleOverrides["featurePersonalSafetyPromo"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureAcsWhoViewedMeBanner"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureReferralNavDrawer"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureRedeemPromo"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureGoldPremiumGift"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureVerifiedBusinessAwareness"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureBizPriorityCallAwareness"] = false
    TruecallerRuntimeState.featureToggleOverrides["DisableWVMNotifications_65487"] = true
    TruecallerRuntimeState.featureToggleOverrides["ShowSocialProofBanner_60490"] = false
    TruecallerRuntimeState.featureToggleOverrides["EnableACSPremiumPromo_45105"] = false

    // 2. Per-context referral gate -> false
    runCatching {
        ::referralContextGateMethod.hookMethod(returnFalse)
    }

    // 3. Search history Share & Invite cards -> false
    runCatching {
        ::feedbackShareCardMethod.hookMethod(returnFalse)
    }
    runCatching {
        ::feedbackInviteCardMethod.hookMethod(returnFalse)
    }
}

val DisableNags = patch(
    name = "Disable Nags",
    description = "Hides default dialer, permission, survey, invalid-profile, and call-log tabs migration tooltip reminders.",
) {
    TruecallerRuntimeState.featureToggleOverrides["featureDefaultDialerInterstitial"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureDefaultDialerPermanentSpace"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureNotificationsPermissionBanner"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureDOOABanner"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureDisableBatteryOptimizationBanner"] = false
    TruecallerRuntimeState.featureToggleOverrides["featurePeriodicallyCheckPermissions"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureRatingsAndReviewsSurveys"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureBlockSurveyFlow"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureFeedbackSurvey"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureInvalidProfileNotification"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureCtTabsMigrationTooltip"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureMessagingShortcutNudge"] = false
}

val HideSurveys = patch(
    name = "Hide Surveys",
    description = "Disables Truecaller feedback survey eligibility checks across details, block, and after-call screens.",
) {
    runCatching {
        ::surveyEligibilityMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
    }
}

val HideScamFeed = patch(
    name = "Hide Scam Feed",
    description = "Turns off the Scam Feed master feature switch, hiding its tab and notifications.",
) {
    runCatching {
        ::scamFeedFeatureMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
    }
}

val DisableUpdatePrompts = patch(
    name = "Disable Update Prompts",
    description = "Disables soft and forced in-app update prompts by returning false/NONE.",
) {
    runCatching {
        ::startUpdateMethod.hookMethod(
            XC_MethodReplacement.returnConstant(java.lang.Boolean.FALSE)
        )
    }

    runCatching {
        val noneUpdateType = classLoader.loadClass(FORCED_UPDATE_TYPE_CLASS)
            .getField("NONE")
            .get(null)
        if (noneUpdateType != null) {
            ::forcedUpdateTypeMethod.hookMethod(XC_MethodReplacement.returnConstant(noneUpdateType))
        }
    }
}

val PassAgeVerificationErrors = patch(
    name = "Pass Age Verification Errors",
    description = "Lets sign-up continue when Google Play Age Signals cannot answer (error codes pass like outside US/BR; real age answers remain unchanged).",
) {
    runCatching {
        val passField = ::ageSignalsPassSingletonFields.fieldList.singleOrNull() ?: return@runCatching
        passField.isAccessible = true
        val passValue = passField.get(null) ?: return@runCatching
        ::ageSignalsErrorMapperMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.returnConstant(passValue)) }
        }
    }
}

val ReturnToCallLog = patch(
    name = "Return to Call Log After Calls",
    description = "Stops the contact details screen from opening automatically after outgoing calls placed in Truecaller (#232).",
    use = false,
) {
    TruecallerRuntimeState.featureToggleOverrides["showDVPostInAppCall_53449"] = false
    TruecallerRuntimeState.featureToggleOverrides["showDVPostPSTNCallFromACS_56352"] = false
}

val HideYouTab = patch(
    name = "Hide You Tab",
    description = "Hides the bottom-bar You tab and restores the profile button in the search bar (#252).",
    use = false,
) {
    runCatching {
        ::hideYouTabSwitchMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.returnConstant(false)) }
        }
    }
}

val HideLinkedInVerify = patch(
    name = "Hide Verify on LinkedIn",
    description = "Hides the sticky 'Verify on LinkedIn' promo card on your profile (#252).",
    use = false,
) {
    runCatching {
        ::linkedInPromoStateConstructors.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        if (param.args.isNotEmpty()) {
                            param.args[0] = false
                        }
                    }
                }
            }
        }
    }
}

val PlainCallerAnnouncement = patch(
    name = "Plain Caller Announcement",
    description = "Announce caller ID says \"Call from <name>\" without mentioning Truecaller.",
    use = false,
) {
    runCatching {
        val res = appContext.resources
        val pkg = appContext.packageName
        val brandedId = res.getIdentifier("incoming_call_announcement_prefix", "string", pkg)
        val plainId = res.getIdentifier("VisiblePushCallerIdTitle", "string", pkg)
        if (brandedId == 0 || plainId == 0) return@runCatching
        val getStringMethod = XposedHelpers.findMethodExact(
            Context::class.java,
            "getString",
            Int::class.javaPrimitiveType!!,
            Array<Any>::class.java,
        )
        ::announceCallerIdSpeakMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod(
                    scopedHook(getStringMethod) {
                        before { param ->
                            if (param.args.getOrNull(0) == brandedId) {
                                param.args[0] = plainId
                            }
                        }
                    },
                )
            }
        }
    }
}

val ApplySharedOverrides = patch(
    name = "",
    description = "Internal runner for Truecaller feature toggle resolvers and privacy/telemetry SharedPreferences overrides.",
) {
    // Unified feature-toggle resolver hook (single hook per resolver, O(1) lookup)
    if (TruecallerRuntimeState.featureToggleOverrides.isNotEmpty()) {
        runCatching {
            ::featureToggleResolverMethods.dexMethodList.forEach { method ->
                runCatching {
                    method.hookMethod {
                        before { param ->
                            val key = param.args.getOrNull(0) as? String ?: return@before
                            val override = TruecallerRuntimeState.featureToggleOverrides[key]
                            if (override != null) {
                                param.result = override
                            }
                        }
                    }
                }
            }
        }
    }

    // Unified SharedPreferencesImpl.getBoolean hook (forced values + privacy default fallbacks)
    if (TruecallerRuntimeState.forcedBooleanPrefs.isNotEmpty() ||
        TruecallerRuntimeState.defaultBooleanPrefs.isNotEmpty()
    ) {
        runCatching {
            XposedHelpers.findAndHookMethod(
                "android.app.SharedPreferencesImpl",
                classLoader,
                "getBoolean",
                String::class.java,
                java.lang.Boolean.TYPE,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args[0] as? String ?: return
                        val forced = TruecallerRuntimeState.forcedBooleanPrefs[key]
                        if (forced != null) {
                            param.result = forced
                            return
                        }
                        val defaultOverride = TruecallerRuntimeState.defaultBooleanPrefs[key]
                        if (defaultOverride != null) {
                            param.args[1] = defaultOverride
                        }
                    }
                }
            )
        }
    }
}
