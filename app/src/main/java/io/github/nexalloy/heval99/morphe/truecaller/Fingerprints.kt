package io.github.nexalloy.heval99.morphe.truecaller

import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findFieldListDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.FieldData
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
internal const val BOTTOM_BAR_BUTTON_TYPE_CLASS = "com.truecaller.bottombar.BottomBarButtonType"
internal const val FAMILY_MEMBER_ROLE_CLASS = "com.truecaller.familyprotect.api.model.Family\$MemberRole"
internal const val INPUT_USER_TYPING_KIND_CLASS =
    "com.truecaller.api.services.messenger.v1.models.input.InputUserTypingKind"
internal const val INPUT_REPORT_TYPE_CLASS =
    "com.truecaller.api.services.messenger.v1.models.input.InputReportType"
internal const val SEND_RESULT_CLASS = "com.truecaller.messaging.transport.im.SendResult"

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

private data class AnalyticsTrackerMethods(
    val suspendTrack: MethodData,
    val track: MethodData,
    val dispatch: MethodData,
)

private fun org.luckypray.dexkit.DexKitBridge.findAnalyticsTrackerMethods(): AnalyticsTrackerMethods? {
    val trackerClass = findMethod {
        matcher {
            name = "<init>"
            returnType = "void"
            addUsingString("Analytics", StringMatchType.Equals)
        }
    }.firstOrNull { ctor ->
        val cls = ctor.declaredClass ?: return@firstOrNull false
        val hasCoroutineContextGetter = cls.methods.any {
            it.name == "getCoroutineContext" && it.paramCount == 0
        }
        if (!hasCoroutineContextGetter) return@firstOrNull false
        val hasContextPlus = ctor.invokes.any {
            it.className == "kotlin.coroutines.CoroutineContext" && it.name == "plus"
        }
        val hasCoroutineNameCtor = ctor.invokes.any {
            it.name == "<init>" && it.paramTypeNames == listOf("java.lang.String")
        }
        hasContextPlus && hasCoroutineNameCtor
    }?.declaredClass ?: return null

    val instanceMethods = trackerClass.methods.filter {
        it.isConcreteInstance() && it.name != "<init>" && it.name != "<clinit>"
    }
    val suspendTrack = instanceMethods.singleOrNull { method ->
        val params = method.paramTypeNames
        method.returnTypeName == "java.lang.Object" &&
            params.size == 2 &&
            !params[0].startsWith("java.") &&
            params[0] !in PRIMITIVE_TYPES
    } ?: return null
    val eventType = suspendTrack.paramTypeNames[0]
    val track = instanceMethods.singleOrNull { method ->
        method.returnTypeName == "void" && method.paramTypeNames == listOf(eventType)
    } ?: return null
    val dispatch = instanceMethods.singleOrNull { method ->
        method.returnTypeName == "void" &&
            method.paramCount == 1 &&
            method.paramTypeNames[0] != eventType &&
            method.invokes.any { inv ->
                inv.className == trackerClass.name &&
                    inv.name == track.name &&
                    inv.paramTypeNames == listOf(eventType)
            }
    } ?: return null
    return AnalyticsTrackerMethods(suspendTrack = suspendTrack, track = track, dispatch = dispatch)
}

val analyticsTrackerVoidMethods = findMethodListDirect {
    val found = findAnalyticsTrackerMethods() ?: return@findMethodListDirect emptyList()
    listOf(found.track, found.dispatch)
}

val analyticsTrackerSuspendMethods = findMethodListDirect {
    val found = findAnalyticsTrackerMethods() ?: return@findMethodListDirect emptyList()
    listOf(found.suspendTrack)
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
// 5. Age Signals Error Pass, You Tab & LinkedIn Promo
// =============================================================================

private fun org.luckypray.dexkit.DexKitBridge.findAgeSignalsErrorPassTarget(): Pair<MethodData, FieldData>? {
    val checkerClass = findMethod {
        matcher {
            addUsingString("PLAY_STORE_NOT_FOUND", StringMatchType.Equals)
            addUsingString("PLAY_STORE_VERSION_OUTDATED", StringMatchType.Equals)
            addUsingString("APP_NOT_OWNED", StringMatchType.Equals)
            addUsingString("SDK_VERSION_OUTDATED", StringMatchType.Equals)
        }
    }.firstOrNull()?.declaredClassName ?: return null

    val mapper = findMethod {
        matcher {
            declaredClass(checkerClass)
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
            paramTypes(listOf("int"))
            addUsingString("US", StringMatchType.Equals)
            addUsingString("BR", StringMatchType.Equals)
        }
    }.singleOrNull { !it.returnTypeName.startsWith("java.") && it.returnTypeName !in PRIMITIVE_TYPES }
        ?: return null

    val insns = mapper.instructions
    val switchIndex = insns.indexOfFirst { Opcode.fromInt(it.opcode) == Opcode.PACKED_SWITCH }
    if (switchIndex < 0) return null
    val passIns = insns.getOrNull(switchIndex + 1) ?: return null
    val retIns = insns.getOrNull(switchIndex + 2) ?: return null
    if (Opcode.fromInt(passIns.opcode) != Opcode.SGET_OBJECT ||
        Opcode.fromInt(retIns.opcode) != Opcode.RETURN_OBJECT
    ) {
        return null
    }
    val passField = passIns.fieldRef ?: return null
    if (passField.typeName != passField.className) return null
    return mapper to passField
}

val ageSignalsErrorMapperMethods = findMethodListDirect {
    findAgeSignalsErrorPassTarget()?.first?.let(::listOf).orEmpty()
}

val ageSignalsPassSingletonFields = findFieldListDirect {
    findAgeSignalsErrorPassTarget()?.second?.let(::listOf).orEmpty()
}

val hideYouTabSwitchMethods = findMethodListDirect {
    val tabListParams = listOf("boolean", FAMILY_MEMBER_ROLE_CLASS, "int", "int", "int", "boolean")
    val builders = findMethod {
        matcher {
            returnType = "void"
            paramTypes(listOf("android.util.SparseIntArray"))
        }
    }.filter { method ->
        val insns = method.instructions
        val hasCalls = insns.any {
            Opcode.fromInt(it.opcode) == Opcode.SGET_OBJECT &&
                it.fieldRef?.className == BOTTOM_BAR_BUTTON_TYPE_CLASS &&
                it.fieldRef?.name == "CALLS"
        }
        val hasMessages = insns.any {
            Opcode.fromInt(it.opcode) == Opcode.SGET_OBJECT &&
                it.fieldRef?.className == BOTTOM_BAR_BUTTON_TYPE_CLASS &&
                it.fieldRef?.name == "MESSAGES"
        }
        hasCalls && hasMessages
    }
    val listCall = builders.flatMap { it.invokes }
        .filter { it.returnTypeName == "java.util.List" && it.paramTypeNames == tabListParams }
        .distinctBy { it.descriptor }
        .singleOrNull()
        ?: return@findMethodListDirect emptyList()

    val assembler = listCall.declaredClass ?: return@findMethodListDirect emptyList()
    assembler.methods.filter { method ->
        if (!method.isConcreteInstance() || method.name == "<init>" || method.name == "<clinit>") {
            return@filter false
        }
        if (method.returnTypeName != "boolean" || method.paramCount != 0) return@filter false
        val interfaceCalls = method.instructions
            .filter {
                val op = Opcode.fromInt(it.opcode)
                op == Opcode.INVOKE_INTERFACE || op == Opcode.INVOKE_INTERFACE_RANGE
            }
            .mapNotNull { it.methodRef }
        interfaceCalls.any { it.className == "kotlin.Lazy" && it.name == "getValue" } &&
            interfaceCalls.any {
                it.className != "kotlin.Lazy" && it.returnTypeName == "boolean" && it.paramCount == 0
            }
    }.singleOrNull()?.let(::listOf).orEmpty()
}

val linkedInPromoStateConstructors = findMethodListDirect {
    val stateClass = findMethod {
        matcher {
            returnType = "java.lang.String"
            paramCount = 0
            addUsingString("LinkedInStickyPromoViewState(", StringMatchType.StartsWith)
        }
    }.singleOrNull()?.declaredClass ?: return@findMethodListDirect emptyList()

    stateClass.methods.filter { it.name == "<init>" }
        .singleOrNull()
        ?.takeIf { it.paramTypeNames == listOf("boolean") }
        ?.let(::listOf)
        .orEmpty()
}

// =============================================================================
// 6. Chat Privacy & Plain Caller Announcement
// =============================================================================

val typingSenderMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "java.lang.Object"
            paramCount = 4
        }
    }.filter { method ->
        val params = method.paramTypeNames
        method.isConcreteInstance() &&
            method.name != "<init>" &&
            params[1] == "boolean" &&
            params[2] == INPUT_USER_TYPING_KIND_CLASS &&
            params[0] !in PRIMITIVE_TYPES &&
            params[3] !in PRIMITIVE_TYPES
    }.singleOrNull()?.let(::listOf).orEmpty()
}

val reportSenderMethods = findMethodListDirect {
    findMethod {
        matcher {
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
            returnType = SEND_RESULT_CLASS
            paramTypes(listOf<String?>(INPUT_REPORT_TYPE_CLASS, "java.lang.String", "java.lang.Long", null))
        }
    }.filter { it.isConcreteInstance() && it.name != "<init>" }
        .singleOrNull()?.let(::listOf).orEmpty()
}

val announceCallerIdSpeakMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "void"
            addUsingString("keyAnnounceCallerIdText", StringMatchType.Equals)
            addUsingString("[CALLERID]", StringMatchType.Equals)
        }
    }.filter { method ->
        method.invokes.any {
            it.className == "android.content.Context" &&
                it.name == "getString" &&
                it.paramTypeNames == listOf("int", "java.lang.Object[]") &&
                it.returnTypeName == "java.lang.String"
        }
    }
}
