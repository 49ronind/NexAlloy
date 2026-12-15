package io.github.nexalloy.heval99.morphe.truecaller

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.callMethodOrNull
import io.github.nexalloy.patch
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

private object AfterCallContactsSupporter {
    private const val TYPE_INCOMING = 1
    private const val TYPE_OUTGOING = 2
    private const val TYPE_MISSED = 3
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val CACHE_MAX_SIZE = 256

    private val phoneLookupCache = ConcurrentHashMap<String, Pair<Boolean, Long>>()

    private fun isPhonebookSaved(context: Context, number: String?): Boolean {
        val trimmed = number?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val now = System.currentTimeMillis()
        val cached = phoneLookupCache[trimmed]
        if (cached != null && now - cached.second < CACHE_TTL_MS) {
            return cached.first
        }
        val saved = runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(trimmed),
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null,
            )?.use { cursor ->
                cursor.moveToNext()
            } ?: false
        }.getOrDefault(false)
        if (phoneLookupCache.size >= CACHE_MAX_SIZE) {
            phoneLookupCache.clear()
        }
        phoneLookupCache[trimmed] = saved to now
        return saved
    }

    private fun isSavedByLookup(
        context: Context,
        normalized: String?,
        raw: String?,
    ): Boolean {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        if (isPhonebookSaved(context, normalized)) return true
        if (!raw.isNullOrBlank() && raw != normalized && isPhonebookSaved(context, raw)) return true
        return false
    }

    fun shouldSuppress(
        context: Context,
        historyEvent: Any?,
        typeField: Field,
        contactField: Field,
        normalizedField: Field,
        rawField: Field,
        contactSaved: Method,
    ): Boolean {
        if (historyEvent == null) return false
        val type = (typeField.get(historyEvent) as? Int) ?: return false
        if (type != TYPE_INCOMING && type != TYPE_OUTGOING && type != TYPE_MISSED) return false
        if (type == TYPE_MISSED && !TruecallerRuntimeState.hideAfterCallMissedContacts) return false

        val contact = contactField.get(historyEvent)
        val phonebook = contact != null && (contactSaved.invoke(contact) as? Boolean == true)
        if (phonebook) return true

        val normalized = normalizedField.get(historyEvent) as? String
        val raw = rawField.get(historyEvent) as? String
        return isSavedByLookup(context, normalized, raw)
    }
}

private val PB_GETTER_NAMES = setOf(
    "getUnlockedPbIncomingAccept",
    "getUnlockedPbIncomingDismiss",
    "getUnlockedPbIncomingDismissNotification",
    "getUnlockedPbOutgoing",
    "getLockedPbIncomingAccept",
    "getLockedPbIncomingDismiss",
    "getLockedPbOutgoing",
)

private val PB_MISSED_GETTER_NAMES = setOf(
    "getUnlockedPbMissed",
    "getLockedPbMissed",
)

val HideAssistantTab = patch(
    name = "Hide Assistant Tab",
    description = "Turns off Call Assistant, hides its tab, and disables in-call Assistant hints.",
    use = false,
) {
    runCatching {
        ::callAssistantFeatureMethod.hookMethod(XC_MethodReplacement.returnConstant(false))
    }
    TruecallerRuntimeState.featureToggleOverrides["EnableAssistantHintForIncomingCalls_44218"] = false
    TruecallerRuntimeState.featureToggleOverrides["EnableAssistantHintForOngoingCalls_44401"] = false
}

val HideFamilyButton = patch(
    name = "Hide Family Button",
    description = "Turns off Family Protection and Family plan toggles, hiding their entry points.",
    use = false,
) {
    TruecallerRuntimeState.featureToggleOverrides["featureFamilyProtect"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureFamilyPlan"] = false
}

val HideAfterCallForContacts = patch(
    name = "Hide After-Call for Contacts",
    description = "Hides the after-call screen (including WhatsApp and reminders) for saved phonebook contacts.",
    use = false,
) {
    TruecallerRuntimeState.featureToggleOverrides["featureShowACSAllIncoming"] = false
    TruecallerRuntimeState.featureToggleOverrides["featureShowACSAllOutgoing"] = false

    val doNothingBehavior = runCatching {
        classLoader.loadClass(FACS_BEHAVIOR_CLASS).getField("DO_NOTHING").get(null)
    }.getOrNull()

    if (doNothingBehavior != null) {
        runCatching {
            ::fullscreenAcsConfigMethods.dexMethodList
                .filter { it.name in PB_GETTER_NAMES }
                .forEach { method ->
                    runCatching {
                        method.hookMethod(XC_MethodReplacement.returnConstant(doNothingBehavior))
                    }
                }
        }
    }

    runCatching {
        val typeField = ::historyEventTypeField.field.apply { isAccessible = true }
        val contactField = ::historyEventContactField.field.apply { isAccessible = true }
        val normalizedField = ::historyEventNormalizedNumberField.field.apply { isAccessible = true }
        val rawField = ::historyEventRawNumberField.field.apply { isAccessible = true }
        val contactSaved = ::contactSavedMethod.method.apply { isAccessible = true }

        fun isSuppressed(historyEvent: Any?): Boolean = runCatching {
            AfterCallContactsSupporter.shouldSuppress(
                context = appContext,
                historyEvent = historyEvent,
                typeField = typeField,
                contactField = contactField,
                normalizedField = normalizedField,
                rawField = rawField,
                contactSaved = contactSaved,
            )
        }.getOrDefault(false)

        runCatching {
            ::acsRulesMethod.hookMethod {
                before { param ->
                    if (isSuppressed(param.args.getOrNull(0))) {
                        param.result = false
                    }
                }
            }
        }

        if (doNothingBehavior != null) {
            runCatching {
                ::facsBehaviorMethod.hookMethod {
                    before { param ->
                        if (isSuppressed(param.args.getOrNull(0))) {
                            param.result = doNothingBehavior
                        }
                    }
                }
            }
        }

        runCatching {
            ::afterCallScreenLauncherMethods.dexMethodList.forEach { launcher ->
                runCatching {
                    launcher.hookMethod {
                        before { param ->
                            val historyEvent = param.args.getOrNull(0)?.callMethodOrNull("getHistoryEvent")
                            if (isSuppressed(historyEvent)) {
                                param.result = null
                            }
                        }
                    }
                }
            }
        }
    }
}

val HideAfterCallForMissedContacts = patch(
    name = "Also Hide After-Call for Missed Calls",
    description = "Extends Hide After-Call for Contacts to cover missed calls from saved contacts.",
    use = false,
) {
    TruecallerRuntimeState.hideAfterCallMissedContacts = true

    val doNothingBehavior = runCatching {
        classLoader.loadClass(FACS_BEHAVIOR_CLASS).getField("DO_NOTHING").get(null)
    }.getOrNull()

    if (doNothingBehavior != null) {
        runCatching {
            ::fullscreenAcsConfigMethods.dexMethodList
                .filter { it.name in PB_MISSED_GETTER_NAMES }
                .forEach { method ->
                    runCatching {
                        method.hookMethod(XC_MethodReplacement.returnConstant(doNothingBehavior))
                    }
                }
        }
    }
}

val AgeSignalsErrorPass = patch(
    name = "Bypass Age Signals Errors",
    description = "Passes Play Age Signals check errors at sign-up without blocking US/BR users.",
    use = false,
) {
    runCatching {
        val passField = ::ageSignalsPassField.field.apply { isAccessible = true }
        val passResult = passField.get(null) ?: return@runCatching
        ::ageSignalsErrorMapperMethod.hookMethod(XC_MethodReplacement.returnConstant(passResult))
    }
}
