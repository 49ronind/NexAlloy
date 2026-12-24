package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.privacy

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.methodCall
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.FieldData

private const val APP_LOG_DESC = "Lcom/bytedance/applog/AppLog;"
private const val APPS_FLYER_DESC = "Lcom/appsflyer/AppsFlyerLib;"
private const val MONITOR_CRASH_DESC = "Lcom/bytedance/crash/MonitorCrash;"
private const val ORBU_SERVER_TYPE = "Lttp/orbu/sdk/configuration/model/ServerAPIType;"
private const val ORBU_SERVER_CONFIG = "Lttp/orbu/sdk/configuration/model/ServerConfig;"
private const val REQUEST_BODY = "Lcom/bytedance/im/core/proto/RequestBody;"
private const val REQUEST = "Lcom/bytedance/im/core/proto/Request;"

private val publicStatic = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC)
private val publicFinal = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL)

// --- Telemetry ---

object AppLogOnEventFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onEvent",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
)

object AppLogOnEventV3StringFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onEventV3",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
)

object AppLogOnEventV3JsonFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onEventV3",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/json/JSONObject;"),
)

object AppLogOnEventV3BundleFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onEventV3",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Landroid/os/Bundle;"),
)

object AppLogOnMiscEventFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onMiscEvent",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lorg/json/JSONObject;"),
)

object AppLogFlushFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "flush",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = emptyList(),
)

object AppLogFlushAsyncFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "flushAsync",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = emptyList(),
)

object AppLogOnActivityPauseFingerprint : Fingerprint(
    definingClass = APP_LOG_DESC,
    name = "onActivityPause",
    accessFlags = publicStatic,
    returnType = "V",
    parameters = emptyList(),
)

object InitAppsFlyerClassFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("XY8Lpakui8g4kBcposRgxA"),
)

object InitAppsFlyerRunFingerprint : Fingerprint(
    classFingerprint = InitAppsFlyerClassFingerprint,
    name = "run",
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
)

object FirebaseSetCurrentScreenFingerprint : Fingerprint(
    definingClass = "Lcom/google/firebase/analytics/FirebaseAnalytics;",
    name = "setCurrentScreen",
    accessFlags = publicFinal,
    returnType = "V",
    parameters = listOf("Landroid/app/Activity;", "Ljava/lang/String;", "Ljava/lang/String;"),
)

object MonitorCrashReportCustomErrFingerprint : Fingerprint(
    definingClass = MONITOR_CRASH_DESC,
    name = "reportCustomErr",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "Ljava/lang/Throwable;"),
)

object MonitorCrashReportEventFingerprint : Fingerprint(
    definingClass = MONITOR_CRASH_DESC,
    name = "reportEvent",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "I", "Lorg/json/JSONObject;", "Lorg/json/JSONObject;"),
)

object NpthCoreInitTaskFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/legoImp/task/NpthCoreInitTask;",
    name = "run",
    accessFlags = publicFinal,
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
)

object NpthSecondInitTaskFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/legoImp/task/NpthSecondInitTask;",
    name = "run",
    accessFlags = publicFinal,
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
)

object AppLogSendPackFingerprint : Fingerprint(
    returnType = "I",
    strings = listOf("ss_app_log", "applog_forward"),
    custom = {
        paramCount(10)
    },
)

object AppLogForwardSendFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("trySendForward start requestId={}, url={}"),
    custom = {
        paramCount(3)
    },
)

private val PRIMITIVE_TYPES = setOf(
    "boolean", "byte", "short", "char", "int", "long", "float", "double", "void",
)

private fun isMonitoringBatchParams(paramTypes: List<String>): Boolean =
    paramTypes.size == 2 &&
        paramTypes[0] == "java.lang.String" &&
        paramTypes[1] !in PRIMITIVE_TYPES &&
        !paramTypes[1].endsWith("[]")

val monitoringBatchSendMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "boolean"
            usingStrings(listOf("dict_interval", "force_zstd_timestamp"))
        }
    }.filter { isMonitoringBatchParams(it.paramTypeNames) }
        .distinctBy { it.descriptor }
}

val monitoringErrorSendMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "void"
            usingStrings(listOf("APM-CustomException", "http request:url:"))
        }
    }.filter { isMonitoringBatchParams(it.paramTypeNames) }
        .distinctBy { it.descriptor }
}

object MonitoringSelfReportFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "[B"),
    strings = listOf("Content-Encoding", "44444"),
)

object MonitoringCommandPollFingerprint : Fingerprint(
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("/monitor/collect/c/cloudcontrol/get", "fetchCommandImmediately: url="),
)

object AppLogPrioritySendFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/applog/priority/PriorityCallbackImpl;",
    name = "doHttpPost",
    returnType = "Lcom/bytedance/applog/priority/PriorityHttpResponse;",
    parameters = listOf("Ljava/lang/String;", "[B", "Lkotlin/Pair;"),
)

object InstallActiveCheckFingerprint : Fingerprint(
    returnType = "Z",
    strings = listOf("Register#active http error = "),
    custom = {
        paramCount(6)
    },
)

object OrbuLogSendFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Lttp/orbu/sdk/logging/LogParams;", "L"),
    filters = listOf(
        methodCall(returnType = "Lttp/orbu/sdk/network/request/APIPutLogsDetailsBody;"),
    ),
)

object OrbuServerTypeBaseUrlFingerprint : Fingerprint(
    definingClass = ORBU_SERVER_TYPE,
    name = "getBaseUrl",
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
)

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

val orbuServerConfigInits = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass("ttp.orbu.sdk.configuration.model.ServerConfig")
            name = "<init>"
            paramCount(min = 2)
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            it.paramTypeNames.getOrNull(0) == "ttp.orbu.sdk.configuration.model.ServerAPIType" &&
            it.paramTypeNames.getOrNull(1) == "java.lang.String"
    }
}

// --- CAPTCHA Popups ---

object CaptchaPopupFingerprint : Fingerprint(
    name = "popCaptchaV2",
    returnType = "V",
    strings = listOf("popCaptchaV2 - riskInfo = "),
    custom = {
        declaredClass { className("SecApiImpl", StringMatchType.EndsWith) }
    },
)

object LegacyCaptchaPopupFingerprint : Fingerprint(
    name = "popCaptcha",
    returnType = "V",
    parameters = listOf("Landroid/app/Activity;", "I", "L"),
    strings = listOf("popCaptcha - errorcode = "),
    custom = {
        declaredClass { className("SecApiImpl", StringMatchType.EndsWith) }
    },
)

object LiveHostCaptchaPopupFingerprint : Fingerprint(
    name = "popCaptchaV2",
    returnType = "V",
    parameters = listOf(
        "Landroid/app/Activity;",
        "Ljava/lang/String;",
        "L",
        "Landroidx/fragment/app/Fragment;",
    ),
    custom = {
        declaredClass { className("LiveHostUser", StringMatchType.EndsWith) }
    },
)

val liveHostCaptchaDismissMethod = findMethodDirect {
    val pop = LiveHostCaptchaPopupFingerprint()
    val callbackType = pop.paramTypeNames[2]
    pop.invokes
        .filter {
            it.className == callbackType &&
                (it.accessFlags and DexAccessFlags.STATIC) == 0 &&
                it.returnTypeName == "void" &&
                it.paramCount == 0
        }
        .distinctBy { it.descriptor }
        .single()
}

object BdTuringCaptchaPopupFingerprint : Fingerprint(
    definingClass = "Lcom/tts/oecverify/BdTuring;",
    name = "showVerifyDialog",
    returnType = "V",
    parameters = listOf("Landroid/app/Activity;", "L", "Lcom/tts/oecverify/BdTuringCallback;"),
)

// --- Ghost Mode ---

val storyViewReporters = findMethodListDirect {
    findClass {
        matcher { className("StoryApi", StringMatchType.EndsWith) }
    }.findMethod {
        matcher {}
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            it.name in setOf("reportStoryViewed", "reportUserInteraction", "reportStoryReveal")
    }.distinctBy { it.descriptor }
}

val profileViewReporters = findMethodListDirect {
    findClass {
        matcher { className("ProfileViewerApiService", StringMatchType.EndsWith) }
    }.findMethod {
        matcher {
            name = "reportView"
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0
    }.distinctBy { it.descriptor }
}

private fun DexKitBridge.findSilentRxSingletonField(baseClassName: String): FieldData? {
    val candidates = findClass {
        matcher {
            superClass(baseClassName)
            accessFlags(DexAccessFlags.FINAL)
        }
    }
    return candidates.mapNotNull { cls ->
        // Require zero instance fields and a static final singleton field of self or base type.
        if (cls.fields.any { (it.accessFlags and DexAccessFlags.STATIC) == 0 }) return@mapNotNull null
        val singleton = cls.fields.firstOrNull { f ->
            val flags = f.accessFlags
            (flags and DexAccessFlags.STATIC) != 0 &&
                (flags and DexAccessFlags.FINAL) != 0 &&
                (f.typeName == cls.name || f.typeName == baseClassName)
        } ?: return@mapNotNull null
        val virtualMethods = cls.methods.filter {
            it.isMethod && (it.accessFlags and DexAccessFlags.STATIC) == 0
        }
        if (virtualMethods.size > 2) return@mapNotNull null
        val subscribe = virtualMethods.firstOrNull {
            it.returnTypeName == "void" && it.paramCount == 1
        } ?: return@mapNotNull null
        val ins = subscribe.instructions
        val hasComplete = ins.any { it.methodRef?.name == "complete" }
        val hasNever = ins.any { it.fieldRef?.name == "NEVER" }
        val hasOnSubscribe = ins.any { it.methodRef?.name == "onSubscribe" }
        if (!hasComplete && !hasNever && !hasOnSubscribe) return@mapNotNull null
        val touchesApp = ins.any {
            val owner = it.methodRef?.className ?: return@any false
            owner.startsWith("com.ss.android.") || owner.startsWith("com.bytedance.")
        }
        if (touchesApp) return@mapNotNull null
        val score = when {
            hasComplete -> 0
            hasNever -> 1
            else -> 2
        }
        score to singleton
    }.minByOrNull { it.first }?.second
}

val profileViewSilentField = findFieldDirect {
    val reporter = profileViewReporters().firstOrNull()
        ?: error("GhostMode: no concrete ProfileViewerApiService.reportView found")
    findSilentRxSingletonField(reporter.returnTypeName)
        ?: error("GhostMode: no silent Rx singleton for ${reporter.returnTypeName}")
}

val storyViewSilentField = findFieldDirect {
    val reporter = storyViewReporters().firstOrNull { it.name == "reportStoryViewed" }
        ?: error("GhostMode: no concrete StoryApi.reportStoryViewed found")
    findSilentRxSingletonField(reporter.returnTypeName)
        ?: error("GhostMode: no silent Rx singleton for ${reporter.returnTypeName}")
}

val typingStatusReporters = findMethodListDirect {
    findClass {
        matcher { className("TypingStatusSenderTimer", StringMatchType.EndsWith) }
    }.findMethod {
        matcher {
            returnType = "void"
            paramTypes("java.lang.String")
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
}

object AwemeStatsSenderFingerprint : Fingerprint(
    isStatic = true,
    returnType = "V",
    parameters = listOf(
        "Ljava/lang/String;", "I", "Ljava/lang/String;", "I",
        "Lcom/ss/android/ugc/aweme/feed/model/Aweme;", "Ljava/lang/String;",
        "Lkotlin/jvm/functions/Function1;",
    ),
    strings = listOf("aweme_stats_monitor"),
)

object OnlineStatusRegularReportFingerprint : Fingerprint(
    name = "invokeSuspend",
    accessFlags = publicFinal,
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    strings = listOf("ActivityStatusReporter@261e.doReport\$1"),
)

object OnlineStatusIrregularReportFingerprint : Fingerprint(
    name = "invokeSuspend",
    accessFlags = publicFinal,
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    strings = listOf("ActivityStatusReporter@261e.doReport\$2"),
)

// --- Hide Read Receipts ---

val chatRequestSendMethods = findMethodListDirect {
    findMethod {
        matcher {
            returnType = "long"
            paramTypes(listOf("int", "com.bytedance.im.core.proto.RequestBody", null, "java.lang.Object[]"))
        }
    }.filter { (it.accessFlags and (DexAccessFlags.FINAL or NON_CONCRETE_MASK)) == 0 }
}

object ChatRequestSendWithHeadersFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I", REQUEST_BODY, "L", "Ljava/util/Map;", "[Ljava/lang/Object;"),
    filters = listOf(fieldAccess(definingClass = REQUEST, name = "headers")),
)

object GreetingCardOpenedSendFingerprint : Fingerprint(
    name = "invokeSuspend",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/ss/android/ugc/aweme/api/GreetingCardApi;",
            name = "updateGreetingCard",
        ),
    ),
)

// --- Watch History & Search History (HushFeed Privacy Pack) ---

object ViewReportFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/api/AwemeStatsApi;",
    isStatic = true,
    returnType = "V",
    strings = listOf("basic_vv_batch_size", "homepage_hot"),
    custom = {
        paramCount(1)
    },
)

object ViewReportFlushFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/api/AwemeStatsApi;",
    isStatic = true,
    returnType = "V",
    parameters = listOf("Ljava/util/List;"),
    strings = listOf("first_install_time"),
)

object SearchHistoryRecordFingerprint : Fingerprint(
    isStatic = false,
    returnType = "V",
    parameters = listOf("Lcom/ss/android/ugc/aweme/search/model/SearchHistory;", "Ljava/lang/String;"),
    strings = listOf("recordSearchHistory, repo:"),
)

// --- Keep Unsent Messages (HushFeed) ---

object RecallApplyFingerprint : Fingerprint(
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "Lcom/bytedance/im/core/proto/MessageBody;", "I"),
    strings = listOf(
        "RecallMessageUpdater",
        "No server message id is found.",
        "msg to recalled is not found: ",
    ),
)

val recallAppliedResultInit = findMethodDirect {
    RecallApplyFingerprint().invokes
        .filter { it.name == "<init>" && it.paramTypeNames == listOf("java.lang.Integer") }
        .last()
}

val messageContentGetter = findMethodDirect {
    findMethod {
        matcher {
            name = "getContent"
            returnType = "java.lang.String"
            paramCount(0)
        }
    }.single { method ->
        val cls = method.declaredClass ?: return@single false
        cls.methods.any { it.name == "getContentPB" } &&
            cls.methods.any { it.name == "getLocalExtValue" } &&
            cls.methods.any { it.name == "getMsgId" && it.returnTypeName == "long" }
    }
}

