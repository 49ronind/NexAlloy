package io.github.nexalloy.heval99.morphe.truecaller

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedHelpers
import io.github.nexalloy.patch

private const val PHONEBOOK_MOBILE_SELECTION =
    "data_type = ? AND data_phonebook_id NOT NULL AND data8 = ?"
private const val EMPTY_PHONEBOOK_MOBILE_SELECTION =
    "$PHONEBOOK_MOBILE_SELECTION AND 0"

val DisableContactUpload = patch(
    name = "Disable Contact Upload",
    description = "Prevents bulk mobile contact discovery uploads, Call Assistant whitelist sync, and contact-editor name suggestion uploads.",
) {
    // 1. Empty out the bulk mobile-number ContentResolver query used by IM discovery & Premium presence jobs
    runCatching {
        XposedHelpers.findAndHookMethod(
            ContentResolver::class.java,
            "query",
            Uri::class.java,
            Array<String>::class.java,
            String::class.java,
            Array<String>::class.java,
            String::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args[2] == PHONEBOOK_MOBILE_SELECTION) {
                        param.args[2] = EMPTY_PHONEBOOK_MOBILE_SELECTION
                    }
                }
            }
        )
    }

    runCatching {
        XposedHelpers.findAndHookMethod(
            ContentResolver::class.java,
            "query",
            Uri::class.java,
            Array<String>::class.java,
            String::class.java,
            Array<String>::class.java,
            String::class.java,
            CancellationSignal::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args[2] == PHONEBOOK_MOBILE_SELECTION) {
                        param.args[2] = EMPTY_PHONEBOOK_MOBILE_SELECTION
                    }
                }
            }
        )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            XposedHelpers.findAndHookMethod(
                ContentResolver::class.java,
                "query",
                Uri::class.java,
                Array<String>::class.java,
                Bundle::class.java,
                CancellationSignal::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val queryArgs = param.args[2] as? Bundle ?: return
                        if (queryArgs.getString(ContentResolver.QUERY_ARG_SQL_SELECTION) == PHONEBOOK_MOBILE_SELECTION) {
                            val mutated = Bundle(queryArgs)
                            mutated.putString(
                                ContentResolver.QUERY_ARG_SQL_SELECTION,
                                EMPTY_PHONEBOOK_MOBILE_SELECTION,
                            )
                            param.args[2] = mutated
                        }
                    }
                }
            )
        }
    }

    // 2. Call Assistant whitelist sync & contact-editor name suggestion toggles
    TruecallerRuntimeState.featureToggleOverrides["featureCallAssistantNumberSync"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureContactEditorNameSuggestion"] = false
}

val DisableWhoViewedMe = patch(
    name = "Disable Who Viewed Me",
    description = "Turns off Who Viewed Me reporting so Truecaller does not notify others when you view their profile.",
) {
    TruecallerRuntimeState.featureToggleOverrides["featureWhoViewedMe"] = false
}

val DisableTelemetry = patch(
    name = "Disable Telemetry",
    description = "Disables AppStartTracker, CleverTap, AppsFlyer, Crashlytics, Firebase Sessions, first-party AnalyticsTracker, and telemetry reporting toggles.",
) {
    // 1. AppStartTracker
    runCatching {
        ::appStartTrackerEnableTrackingMethod.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }

    // 2. CleverTap push overloads
    runCatching {
        ::cleverTapPushMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    // 3. AppsFlyer start overloads
    runCatching {
        ::appsFlyerStartMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    // 4. CleverTap master pref -> false
    TruecallerRuntimeState.forcedBooleanPrefs["featureCleverTap"] = false

    // 5. Crashlytics DataCollectionArbiter getters -> false
    runCatching {
        ::crashlyticsCollectionGetterMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.returnConstant(false)) }
        }
    }

    // 6. Firebase Sessions local override -> Boolean.FALSE
    runCatching {
        ::sessionsEnabledOverrideMethod.hookMethod(
            XC_MethodReplacement.returnConstant(java.lang.Boolean.FALSE)
        )
    }

    // 7. First-party telemetry reporting toggles
    TruecallerRuntimeState.featureToggleOverrides["featureAppsInstalledHeartbeat"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureUploadTelecomOperatorNames"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureAppProcessHeartbeatReporter"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureCleverTapNotificationsTracking"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureTrackWearables_50625"] = false
    TruecallerRuntimeState.featureToggleOverrides["trackOtherVerificationApps_62593"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureViewImpressionPixels"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureFireClickCoordinateEventPixel"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureDiagnosticContactDataCollection"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureBackgroundWorkMetrics"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureLogSharedPrefsStats"] = false

    // 8. First-party AnalyticsTracker (CoroutineName("Analytics")): drop track(event), dispatch(result), and suspend track(event)
    runCatching {
        ::analyticsTrackerVoidMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }
    runCatching {
        val targetUnit = resolveTargetUnit(classLoader) ?: return@runCatching
        ::analyticsTrackerSuspendMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.returnConstant(targetUnit)) }
        }
    }
}

val PrivacyDefaults = patch(
    name = "Privacy Defaults",
    description = "Sets privacy-preserving default fallbacks for availability, profile view notifications, social graph, and business call log sharing.",
) {
    TruecallerRuntimeState.defaultBooleanPrefs["availability_disabled"] = true
    TruecallerRuntimeState.defaultBooleanPrefs["showProfileViewNotifications"] = false
    TruecallerRuntimeState.defaultBooleanPrefs["supernovaOptIn"] = false
    TruecallerRuntimeState.defaultBooleanPrefs["verifiedBusinessCallLogsOptIn"] = false
}

val DisableAutoLaunch = patch(
    name = "Disable Auto-Launch",
    description = "Prevents passive background auto-launch experiments from opening Truecaller on its own.",
) {
    TruecallerRuntimeState.featureToggleOverrides["featureAutoAppLaunchPassive"] = false
}

val HideTypingStatus = patch(
    name = "Hide Typing Status",
    description = "Stops outgoing Truecaller chat typing indicators while keeping messages and incoming indicators working.",
    use = false,
) {
    runCatching {
        ::typingSenderMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        param.result = null
                    }
                }
            }
        }
    }
}

val PrivateReadReceipts = patch(
    name = "Private Read Receipts",
    description = "Stops sending outgoing read receipts (keeping RECEIVED delivery ticks) while still showing when others read yours.",
    use = false,
) {
    runCatching {
        val sendSuccess = classLoader.loadClass(SEND_RESULT_CLASS).getField("SUCCESS").get(null)
            ?: return@runCatching
        val receivedKind = classLoader.loadClass(INPUT_REPORT_TYPE_CLASS).getField("RECEIVED").get(null)
            ?: return@runCatching
        ::reportSenderMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        val kind = param.args.getOrNull(0) ?: return@before
                        if (kind !== receivedKind) {
                            param.result = sendSuccess
                        }
                    }
                }
            }
        }
    }
}
