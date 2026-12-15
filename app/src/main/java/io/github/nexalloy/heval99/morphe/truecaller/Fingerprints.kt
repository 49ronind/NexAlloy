package io.github.nexalloy.heval99.morphe.truecaller

import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import io.github.nexalloy.morphe.writeRegister
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.FieldData
import org.luckypray.dexkit.result.InstructionData
import org.luckypray.dexkit.result.MethodData

internal const val PREMIUM_TIER_CLASS = "com.truecaller.premium.data.tier.PremiumTierType"
internal const val PREMIUM_FEATURE_CLASS = "com.truecaller.premium.data.feature.PremiumFeature"
internal const val PREMIUM_FEATURE_STATUS_CLASS = "com.truecaller.premium.data.feature.PremiumFeatureStatus"
internal const val PRODUCT_KIND_CLASS = "com.truecaller.premium.data.ProductKind"
internal const val PREMIUM_SCOPE_CLASS = "com.truecaller.premium.data.PremiumScope"
internal const val INSURANCE_STATE_CLASS = "com.truecaller.premium.data.InsuranceState"
internal const val PREMIUM_LAUNCH_CONTEXT_STATIC_TOKEN = "PremiumLaunchContext\$Static"
internal const val SUBSCRIPTION_STATUS_WORKER_CLASS =
    "com.truecaller.premium.PremiumSubscriptionStatusNotificationWorker"

internal const val ADS_CONTAINER_CLASS = "com.truecaller.ads.ui.AdsContainer"
internal const val ADS_CONTAINER_LIGHT_CLASS = "com.truecaller.ads.ui.AdsContainerLight"
internal const val ADS_SWITCH_VIEW_CLASS = "com.truecaller.ads.ui.AdsSwitchView"
internal const val AD_LAYOUT_TYPE_CLASS = "com.truecaller.ads.AdLayoutTypeX"
internal const val AD_APP_OPENING_ACTIVITY_CLASS = "com.truecaller.ads.interstitial.AdAppOpeningActivity"
internal const val AD_PLACEMENT_CLASS = "com.truecaller.ads.api.model.ad.AdPlacement"

internal const val FEATURE_STATE_CLASS = "com.truecaller.featuretoggles.FeatureState"
internal const val APP_START_TRACKER_CLASS = "com.truecaller.analytics.technical.AppStartTracker"
internal const val CLEVERTAP_MANAGER_CLASS = "com.truecaller.clevertap.CleverTapManager"
internal const val APPSFLYER_LIB_CLASS = "com.appsflyer.AppsFlyerLib"
internal const val FEEDBACK_DISPLAY_SOURCE_CLASS =
    "com.truecaller.ui.components.FeedbackItemView\$DisplaySource"
internal const val CONTACT_SURVEY_ENTITY_CLASS =
    "com.truecaller.contact.entity.model.ContactSurveyEntity"
internal const val SURVEY_CONFIG_CLASS = "com.truecaller.surveys.data.domain.SurveyConfig"
internal const val UPDATE_TRIGGER_CLASS = "com.truecaller.inappupdate.UpdateTrigger"
internal const val FORCED_UPDATE_TYPE_CLASS = "com.truecaller.forcedupdate.UpdateType"
internal const val FULLSCREEN_ACS_CONFIG_CLASS = "com.truecaller.incallui.utils.FullscreenAcsConfig"
internal const val FACS_BEHAVIOR_CLASS = "com.truecaller.acs.util.FacsBehavior"
internal const val HISTORY_EVENT_CLASS = "com.truecaller.data.entity.HistoryEvent"
internal const val CONTACT_CLASS = "com.truecaller.data.entity.Contact"
internal const val FILTER_MATCH_CLASS = "com.truecaller.blocking.api.model.FilterMatch"
internal const val AFTER_CALL_SCREEN_CLASS = "com.truecaller.acs.AfterCallScreen"
internal const val AFTER_CALL_HISTORY_EVENT_CLASS = "com.truecaller.acs.data.AfterCallHistoryEvent"

private val PRIMITIVE_TYPES = setOf(
    "boolean", "byte", "char", "short", "int", "long", "float", "double", "void"
)

private fun MethodData.isConcreteInstance(): Boolean =
    (accessFlags and (DexAccessFlags.STATIC or DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0

private fun MethodData.isConcrete(): Boolean =
    (accessFlags and (DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0

private fun MethodData.references(token: String): Boolean =
    invokes.any { it.descriptor.contains(token) } ||
        instructions.any { ins ->
            ins.methodRef?.descriptor?.contains(token) == true ||
                ins.fieldRef?.descriptor?.contains(token) == true ||
                ins.classRef?.descriptor?.contains(token) == true
        }

// =============================================================================
// Shared Feature-Toggle Resolvers
// =============================================================================

val featureToggleResolverMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf("java.lang.String", FEATURE_STATE_CLASS))
        }
    }.filter { it.isConcreteInstance() }
}

// =============================================================================
// 1. Enable Premium
// =============================================================================

val premiumTierMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = PREMIUM_TIER_CLASS
            paramCount = 0
            addUsingString("premiumLevel", StringMatchType.Equals)
        }
    }.single()
}

val isPremiumMethod = findMethodDirect {
    val storeClass = findMethod {
        matcher {
            returnType = PREMIUM_TIER_CLASS
            paramCount = 0
            addUsingString("premiumLevel", StringMatchType.Equals)
        }
    }.single().declaredClassName

    val graceMethods = findMethod {
        matcher {
            declaredClass(storeClass)
            returnType = "boolean"
            paramCount = 0
            addUsingString("isInGracePeriod", StringMatchType.Equals)
        }
    }.map { it.descriptor }.toSet()

    findMethod {
        matcher {
            declaredClass(storeClass)
            returnType = "boolean"
            paramCount = 0
            addUsingString("isPremiumExpired", StringMatchType.Equals)
        }
    }.first { it.descriptor !in graceMethods }
}

val featureStatusIncludedMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf(PREMIUM_FEATURE_STATUS_CLASS))
            accessFlags(DexAccessFlags.STATIC)
        }
    }.first { it.references("INCLUDED") }
}

val featureAvailableMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf(PREMIUM_FEATURE_CLASS, "boolean"))
            addUsingString("disabledPremiumFeatures", StringMatchType.Equals)
        }
    }.single()
}

val premiumStateConstructor = findMethodDirect {
    val stateClass = findMethod {
        matcher {
            returnType = "java.lang.String"
            paramCount = 0
            addUsingString("PremiumState(isPremium=", StringMatchType.StartsWith)
        }
    }.single().declaredClassName

    findMethod {
        matcher {
            declaredClass(stateClass)
            name = "<init>"
            returnType = "void"
            paramTypes(
                listOf(
                    "boolean",
                    PREMIUM_TIER_CLASS,
                    PRODUCT_KIND_CLASS,
                    PREMIUM_SCOPE_CLASS,
                    INSURANCE_STATE_CLASS,
                )
            )
        }
    }.single()
}

val subscriptionStatusWorkerDoWork = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(SUBSCRIPTION_STATUS_WORKER_CLASS)
            name = "doWork"
            returnType = "java.lang.Object"
        }
    }.first { it.isConcrete() }
}

val workResultNoArgConstructor = findMethodDirect {
    val successClass = findMethod {
        matcher {
            returnType = "java.lang.String"
            paramCount = 0
            addUsingString("Success {mOutputData=", StringMatchType.Contains)
        }
    }.firstOrNull()?.declaredClassName

    val successCtor = successClass?.let { cls ->
        findMethod {
            matcher {
                declaredClass(cls)
                name = "<init>"
                paramCount = 0
            }
        }.firstOrNull()
    }

    successCtor ?: run {
        val failureClass = findMethod {
            matcher {
                returnType = "java.lang.String"
                paramCount = 0
                addUsingString("Failure {mOutputData=", StringMatchType.Contains)
            }
        }.single().declaredClassName

        findMethod {
            matcher {
                declaredClass(failureClass)
                name = "<init>"
                paramCount = 0
            }
        }.single()
    }
}

val premiumStatusWriterMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "java.lang.Object"
            paramCount = 2
            addUsingString("premiumHadPremiumBefore", StringMatchType.Contains)
            addUsingString("entitledCatalogItemIds", StringMatchType.Contains)
        }
    }.first { m -> m.paramTypeNames.all { it !in PRIMITIVE_TYPES } }
}

val premiumTabScreenStateMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "java.lang.Object"
            paramCount = 1
            addUsingString("isSubscriptionOnHoldOrPaused", StringMatchType.Equals)
        }
    }.first { m ->
        m.paramTypeNames.firstOrNull() !in PRIMITIVE_TYPES &&
            m.references(PREMIUM_LAUNCH_CONTEXT_STATIC_TOKEN)
    }
}

// =============================================================================
// 2. Disable Ads
// =============================================================================

val adViewBindMethods = findMethodListDirect {
    val bannerHolder = findMethod {
        matcher {
            declaredClass(ADS_SWITCH_VIEW_CLASS)
            returnType = "void"
            paramTypes(listOf<String?>(null, AD_LAYOUT_TYPE_CLASS))
        }
    }.firstOrNull { it.isConcreteInstance() && it.name != "<init>" }
        ?.paramTypeNames?.firstOrNull()
        ?: return@findMethodListDirect emptyList()

    val containerMethods = findMethod {
        matcher {
            declaredClass(ADS_CONTAINER_CLASS)
            returnType = "void"
            paramCount(min = 1)
        }
    }.filter { it.isConcreteInstance() && it.name != "<init>" }

    val lightMethods = findMethod {
        matcher {
            declaredClass(ADS_CONTAINER_LIGHT_CLASS)
            returnType = "void"
            paramCount(min = 1)
        }
    }.filter { it.isConcreteInstance() && it.name != "<init>" }

    val switchMethods = findMethod {
        matcher {
            declaredClass(ADS_SWITCH_VIEW_CLASS)
            returnType = "void"
            paramCount(min = 1)
        }
    }.filter { it.isConcreteInstance() && it.name != "<init>" }

    val layoutConfig = containerMethods.firstOrNull {
        it.paramCount >= 2 && it.paramTypeNames[0] == bannerHolder
    }?.paramTypeNames?.get(1)

    val nativeHolders = if (layoutConfig != null) {
        (containerMethods + lightMethods)
            .filter {
                it.paramCount >= 2 &&
                    it.paramTypeNames[1] == layoutConfig &&
                    it.paramTypeNames[0] != bannerHolder
            }
            .map { it.paramTypeNames[0] }
            .toSet()
    } else {
        emptySet()
    }

    val adTypes = nativeHolders + bannerHolder + AD_LAYOUT_TYPE_CLASS
    (containerMethods + lightMethods + switchMethods).filter { method ->
        val firstParam = method.paramTypeNames.firstOrNull()
        firstParam != null && firstParam !in PRIMITIVE_TYPES &&
            method.paramTypeNames.any { it in adTypes }
    }
}

val interstitialAdsEnabledMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramCount = 0
            addUsingString("featureInterstitialAd", StringMatchType.Equals)
        }
    }.single()
}

val adsV2PlacementEnabledMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "java.lang.Object"
            paramTypes(listOf<String?>(AD_PLACEMENT_CLASS, null))
            addUsingString("featureAdsV2OnClList", StringMatchType.Equals)
        }
    }.single()
}

val adsAllowedMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramCount = 0
            addUsingString("qaForceAds", StringMatchType.Contains)
            addUsingString("adsDisabledUntil", StringMatchType.Contains)
        }
    }.single()
}

// =============================================================================
// 3. Privacy & Telemetry
// =============================================================================

val appStartTrackerEnableTrackingMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(APP_START_TRACKER_CLASS)
            name = "enableTracking"
            returnType = "void"
            paramCount = 0
        }
    }.first { it.isConcrete() }
}

val cleverTapPushMethods = findMethodListDirect {
    val targetSignatures = setOf(
        listOf("java.lang.String"),
        listOf("java.lang.String", "java.util.Map"),
    )
    findMethod {
        matcher {
            declaredClass {
                addInterface(CLEVERTAP_MANAGER_CLASS)
            }
            name = "push"
            returnType = "void"
        }
    }.filter { it.isConcrete() && it.paramTypeNames in targetSignatures }
}

val appsFlyerStartMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass(APPSFLYER_LIB_CLASS)
            }
            name = "start"
            returnType = "void"
            paramCount(min = 1)
        }
    }.filter {
        it.isConcrete() && it.paramTypeNames.firstOrNull() == "android.content.Context"
    }
}

val crashlyticsCollectionGetterMethods = findMethodListDirect {
    val keyClasses = findMethod {
        matcher {
            addUsingString("firebase_crashlytics_collection_enabled", StringMatchType.Contains)
        }
    }.map { it.declaredClassName }.toSet()

    val logClasses = findMethod {
        matcher {
            addUsingString("Crashlytics automatic data collection ", StringMatchType.Contains)
        }
    }.map { it.declaredClassName }.toSet()

    val arbiterClasses = keyClasses intersect logClasses
    arbiterClasses.flatMap { cls ->
        findMethod {
            matcher {
                declaredClass(cls)
                returnType = "boolean"
                paramCount = 0
            }
        }.filter { it.isConcrete() }
    }
}

val sessionsEnabledOverrideMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "java.lang.Boolean"
            paramCount = 0
            addUsingString("firebase_sessions_enabled", StringMatchType.Equals)
        }
    }.single()
}

val analyticsTrackerMethods = findMethodListDirect {
    val trackerClass = findMethod {
        matcher {
            name = "<init>"
            returnType = "void"
            addUsingString("Analytics", StringMatchType.Equals)
            declaredClass {
                addMethod {
                    name = "getCoroutineContext"
                    paramCount = 0
                }
            }
        }
    }.firstOrNull { ctor ->
        ctor.invokes.any { it.descriptor.contains("Lkotlin/coroutines/CoroutineContext;->plus(") } &&
            ctor.invokes.any { it.name == "<init>" && it.paramTypeNames == listOf("java.lang.String") }
    }?.declaredClassName ?: return@findMethodListDirect emptyList()

    val instanceMethods = findMethod {
        matcher {
            declaredClass(trackerClass)
        }
    }.filter { it.isConcreteInstance() && it.name != "<init>" }

    val suspendTrack = instanceMethods.singleOrNull { method ->
        method.returnTypeName == "java.lang.Object" &&
            method.paramCount == 2 &&
            method.paramTypeNames[0] !in PRIMITIVE_TYPES &&
            !method.paramTypeNames[0].startsWith("java.")
    } ?: return@findMethodListDirect emptyList()

    val eventType = suspendTrack.paramTypeNames[0]

    val track = instanceMethods.singleOrNull { method ->
        method.returnTypeName == "void" &&
            method.paramTypeNames == listOf(eventType)
    } ?: return@findMethodListDirect emptyList()

    val dispatch = instanceMethods.singleOrNull { method ->
        method.returnTypeName == "void" &&
            method.paramCount == 1 &&
            method.paramTypeNames[0] != eventType &&
            method.invokes.any { inv ->
                inv.declaredClassName == trackerClass &&
                    inv.name == track.name &&
                    inv.paramTypeNames == listOf(eventType)
            }
    } ?: return@findMethodListDirect emptyList()

    listOf(suspendTrack, track, dispatch)
}

// =============================================================================
// 4. Promotions, Surveys, Scam Feed & Update Prompts
// =============================================================================

val referralContextGateMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf("java.lang.String"))
            addUsingString("featureReferralNavigationDrawer", StringMatchType.Equals)
            addUsingString("featureGoPro", StringMatchType.Equals)
        }
    }.single()
}

val feedbackShareCardMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(FEEDBACK_DISPLAY_SOURCE_CLASS)
            name = "shouldShowShare"
            returnType = "boolean"
            paramCount = 0
        }
    }.single()
}

val feedbackInviteCardMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(FEEDBACK_DISPLAY_SOURCE_CLASS)
            name = "shouldShowInviteFriends"
            returnType = "boolean"
            paramCount = 0
        }
    }.single()
}

val surveyEligibilityMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf<String?>(null, CONTACT_SURVEY_ENTITY_CLASS, SURVEY_CONFIG_CLASS))
        }
    }.first { it.isConcrete() }
}

val scamFeedFeatureMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramCount = 0
            addUsingString("featureScamFeed", StringMatchType.Equals)
        }
    }.single()
}

val startUpdateMethod = findMethodDirect {
    val managerClass = findMethod {
        matcher {
            returnType = "java.util.concurrent.CompletableFuture"
            paramTypes(listOf("android.app.Activity", UPDATE_TRIGGER_CLASS))
        }
    }.single().declaredClassName

    findMethod {
        matcher {
            declaredClass(managerClass)
            returnType = "java.lang.Object"
            paramTypes(listOf<String?>("android.app.Activity", UPDATE_TRIGGER_CLASS, null))
        }
    }.single()
}

val forcedUpdateTypeMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = FORCED_UPDATE_TYPE_CLASS
            paramCount = 0
            addUsingString("forcedUpdate_updateType", StringMatchType.Contains)
            addUsingString("forcedUpdate_appVersion", StringMatchType.Contains)
        }
    }.single()
}

// =============================================================================
// 5. Layout, After-Call & Age Signals
// =============================================================================

val callAssistantFeatureMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramCount = 0
            addUsingString("featureCallAssistant", StringMatchType.Equals)
        }
    }.single()
}

val fullscreenAcsConfigMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(FULLSCREEN_ACS_CONFIG_CLASS)
            returnType = FACS_BEHAVIOR_CLASS
            paramCount = 0
        }
    }.filter { it.isConcreteInstance() }
}

val acsRulesMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf(HISTORY_EVENT_CLASS, FILTER_MATCH_CLASS, "boolean", "boolean"))
            addUsingString(
                "ACS for phonebook contacts is disabled or ACS for all incoming",
                StringMatchType.StartsWith,
            )
        }
    }.single()
}

val facsBehaviorMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = FACS_BEHAVIOR_CLASS
            paramTypes(listOf(HISTORY_EVENT_CLASS, "boolean", "boolean", "boolean"))
            addUsingString("afterCallForPbContacts", StringMatchType.Equals)
        }
    }.first { it.references("getUnlockedPbIncomingAccept") }
}

val afterCallScreenLauncherMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                addInterface(AFTER_CALL_SCREEN_CLASS)
            }
            returnType = "void"
            paramTypes(listOf(AFTER_CALL_HISTORY_EVENT_CLASS))
        }
    }.filter { it.isConcreteInstance() }
}

val contactSavedMethod = findMethodDirect {
    val rules = findMethod {
        matcher {
            returnType = "boolean"
            paramTypes(listOf(HISTORY_EVENT_CLASS, FILTER_MATCH_CLASS, "boolean", "boolean"))
            addUsingString(
                "ACS for phonebook contacts is disabled or ACS for all incoming",
                StringMatchType.StartsWith,
            )
        }
    }.single()

    rules.invokes
        .filter {
            it.declaredClassName == CONTACT_CLASS &&
                it.returnTypeName == "boolean" &&
                it.paramCount == 0
        }
        .distinctBy { it.descriptor }
        .single()
}

private val STRING_BUILDER_DESC = "Ljava/lang/StringBuilder;"
private val IGET_OPCODES = setOf(
    Opcode.IGET,
    Opcode.IGET_WIDE,
    Opcode.IGET_OBJECT,
    Opcode.IGET_BOOLEAN,
    Opcode.IGET_BYTE,
    Opcode.IGET_CHAR,
    Opcode.IGET_SHORT,
)
private val CONST_STRING_OPCODES = setOf(
    Opcode.CONST_STRING,
    Opcode.CONST_STRING_JUMBO,
)
private val WIDE_OPCODES = setOf(
    Opcode.MOVE_WIDE,
    Opcode.MOVE_WIDE_FROM16,
    Opcode.MOVE_WIDE_16,
    Opcode.MOVE_RESULT_WIDE,
    Opcode.CONST_WIDE_16,
    Opcode.CONST_WIDE_32,
    Opcode.CONST_WIDE,
    Opcode.CONST_WIDE_HIGH16,
    Opcode.IGET_WIDE,
    Opcode.SGET_WIDE,
    Opcode.AGET_WIDE,
)

private fun List<String>.firstRegisters(first: Int): List<Int> =
    runningFold(first) { reg, type -> reg + if (type == "long" || type == "double") 2 else 1 }.dropLast(1)

private fun MethodData.isStringBuilderAppend(): Boolean =
    declaredClass?.descriptor == STRING_BUILDER_DESC &&
        (name == "append" || name == "<init>") &&
        paramCount == 1

private fun appendOrder(helper: MethodData): List<Int?> {
    val instructions = helper.instructions
    val written = mutableSetOf<Int>()
    val unwrittenSourceRegs = mutableListOf<Int>()
    for (ins in instructions) {
        val dst = ins.writeRegister
        val srcStart = if (dst != null) 1 else 0
        for (i in srcStart until ins.registerCount) {
            val reg = ins.register(i)
            if (reg !in written) unwrittenSourceRegs += reg
        }
        if (dst != null) {
            written += dst
            if (ins.opcodeEnum in WIDE_OPCODES) written += dst + 1
        }
    }
    val firstParamReg = unwrittenSourceRegs.minOrNull() ?: return emptyList()
    val paramByReg = helper.paramTypeNames.firstRegisters(firstParamReg)
        .withIndex()
        .associate { (idx, reg) -> reg to idx }
    return instructions.mapNotNull { ins ->
        if (ins.methodRef?.isStringBuilderAppend() != true) return@mapNotNull null
        ins.registerOrNull(1)?.let(paramByReg::get)
    }
}

private fun DexKitBridge.resolveHistoryEventFields(): Map<String, FieldData> {
    val toStringMethod = findMethod {
        matcher {
            declaredClass(HISTORY_EVENT_CLASS)
            name = "toString"
            returnType = "java.lang.String"
            paramCount = 0
            addUsingString("HistoryEvent:{id=", StringMatchType.StartsWith)
        }
    }.single()

    val instructions = toStringMethod.instructions
    fun writer(beforeIndex: Int, reg: Int): InstructionData? =
        instructions.subList(0, beforeIndex).lastOrNull { it.writeRegister == reg }

    val appended = mutableListOf<InstructionData?>()
    instructions.forEachIndexed { index, ins ->
        val call = ins.methodRef ?: return@forEachIndexed
        val args = (0 until ins.registerCount).map { ins.register(it) }
        if (call.isStringBuilderAppend()) {
            appended += args.getOrNull(1)?.let { writer(index, it) }
            return@forEachIndexed
        }
        if (ins.opcodeEnum != Opcode.INVOKE_STATIC && ins.opcodeEnum != Opcode.INVOKE_STATIC_RANGE) {
            return@forEachIndexed
        }
        val helper = findMethod {
            matcher {
                declaredClass(call.declaredClassName)
                name = call.name
                accessFlags(DexAccessFlags.STATIC)
            }
        }.firstOrNull {
            it.returnTypeName == call.returnTypeName && it.paramTypeNames == call.paramTypeNames
        } ?: return@forEachIndexed
        val slots = call.paramTypeNames.firstRegisters(0)
        appendOrder(helper).forEach { paramIdx ->
            appended += paramIdx?.let { slots.getOrNull(it) }?.let { args.getOrNull(it) }?.let { writer(index, it) }
        }
    }

    val result = mutableMapOf<String, FieldData>()
    appended.zipWithNext().forEach { (labelIns, valueIns) ->
        if (labelIns?.opcodeEnum !in CONST_STRING_OPCODES || valueIns?.opcodeEnum !in IGET_OPCODES) return@forEach
        val text = labelIns?.string ?: return@forEach
        val field = valueIns?.fieldRef ?: return@forEach
        if (!text.endsWith("=") || field.declaredClassName != HISTORY_EVENT_CLASS) return@forEach
        val head = text.removeSuffix("=")
        val name = head.substring(maxOf(head.lastIndexOf('('), head.lastIndexOf(' '), head.lastIndexOf('{')) + 1)
        if (name.isNotEmpty() && name.length < head.length) {
            result[name] = field
        }
    }
    return result
}

val historyEventTypeField = findFieldDirect {
    resolveHistoryEventFields()["type"]
        ?: error("HistoryEvent.type field not found in toString()")
}

val historyEventContactField = findFieldDirect {
    resolveHistoryEventFields()["contact"]
        ?: run {
            val rules = findMethod {
                matcher {
                    returnType = "boolean"
                    paramTypes(listOf(HISTORY_EVENT_CLASS, FILTER_MATCH_CLASS, "boolean", "boolean"))
                    addUsingString(
                        "ACS for phonebook contacts is disabled or ACS for all incoming",
                        StringMatchType.StartsWith,
                    )
                }
            }.single()
            rules.instructions.firstNotNullOf { ins ->
                ins.fieldRef?.takeIf {
                    ins.opcodeEnum == Opcode.IGET_OBJECT &&
                        it.declaredClassName == HISTORY_EVENT_CLASS &&
                        it.className == CONTACT_CLASS
                }
            }
        }
}

val historyEventNormalizedNumberField = findFieldDirect {
    resolveHistoryEventFields()["normalizedNumber"]
        ?: error("HistoryEvent.normalizedNumber field not found in toString()")
}

val historyEventRawNumberField = findFieldDirect {
    resolveHistoryEventFields()["rawNumber"]
        ?: error("HistoryEvent.rawNumber field not found in toString()")
}

private fun DexKitBridge.findAgeSignalsErrorMapper(): MethodData {
    val checkerClass = findMethod {
        matcher {
            addUsingString("PLAY_STORE_NOT_FOUND", StringMatchType.Equals)
            addUsingString("PLAY_STORE_VERSION_OUTDATED", StringMatchType.Equals)
            addUsingString("APP_NOT_OWNED", StringMatchType.Equals)
            addUsingString("SDK_VERSION_OUTDATED", StringMatchType.Equals)
        }
    }.first().declaredClassName

    return findMethod {
        matcher {
            declaredClass(checkerClass)
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
            paramTypes(listOf("int"))
            addUsingString("US", StringMatchType.Equals)
            addUsingString("BR", StringMatchType.Equals)
        }
    }.single { it.returnTypeName !in PRIMITIVE_TYPES }
}

val ageSignalsErrorMapperMethod = findMethodDirect {
    findAgeSignalsErrorMapper()
}

val ageSignalsPassField = findFieldDirect {
    val mapper = findAgeSignalsErrorMapper()
    val insns = mapper.instructions
    val switchIdx = insns.indexOfFirst { it.opcodeEnum == Opcode.PACKED_SWITCH }
    check(switchIdx >= 0) { "AgeSignals error mapper has no packed-switch" }
    val passIns = insns.getOrNull(switchIdx + 1)
    check(passIns?.opcodeEnum == Opcode.SGET_OBJECT) { "AgeSignals default branch is not sget-object" }
    passIns!!.fieldRef!!
}
