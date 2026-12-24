package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.privacy

import android.app.Activity
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import io.github.nexalloy.callMethodOrNull
import io.github.nexalloy.getIntFieldOrNull
import io.github.nexalloy.getObjectFieldOrNull
import io.github.nexalloy.hookMethod
import io.github.nexalloy.patch
import org.json.JSONObject
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.util.Locale

private const val LOCAL_TELEMETRY_URL = "https://localhost/"
private const val DELIVERED_PRIORITY_DATA = "{\"message\":\"success\",\"magic_tag\":\"ss_app_log\"}"

private fun resolveTargetUnit(classLoader: ClassLoader): Any? = runCatching {
    val unitClass = classLoader.loadClass("kotlin.Unit")
    unitClass.declaredFields.firstOrNull {
        Modifier.isStatic(it.modifiers) && it.type == unitClass
    }?.apply { isAccessible = true }?.get(null)
}.getOrNull()

private fun hasTelemetryLabel(url: String): Boolean {
    val schemeEnd = url.indexOf("://")
    val start = if (schemeEnd < 0) 0 else schemeEnd + 3
    var end = start
    while (end < url.length && "/:?#".indexOf(url[end]) < 0) end++
    return url.substring(start, end).split('.').any { it.equals("telemetry", ignoreCase = true) }
}

private fun sanitizeOrbuUrl(url: String?): String? {
    if (url == null || !hasTelemetryLabel(url)) return url
    return LOCAL_TELEMETRY_URL
}

val DisableTelemetry = patch(
    name = "Disable telemetry",
    description = "Blocks AppLog, AppsFlyer, Firebase Analytics, Crash/Npth reporting, and Orbu telemetry uploads (HushFeed).",
    use = false,
) {
    // Void AppLog, Firebase, MonitorCrash, Npth, AppsFlyer init & forward sinks
    listOf(
        AppLogOnEventFingerprint,
        AppLogOnEventV3StringFingerprint,
        AppLogOnEventV3JsonFingerprint,
        AppLogOnEventV3BundleFingerprint,
        AppLogOnMiscEventFingerprint,
        AppLogFlushFingerprint,
        AppLogFlushAsyncFingerprint,
        AppLogOnActivityPauseFingerprint,
        InitAppsFlyerRunFingerprint,
        FirebaseSetCurrentScreenFingerprint,
        MonitorCrashReportCustomErrFingerprint,
        MonitorCrashReportEventFingerprint,
        NpthCoreInitTaskFingerprint,
        NpthSecondInitTaskFingerprint,
        AppLogForwardSendFingerprint,
        MonitoringSelfReportFingerprint,
        MonitoringCommandPollFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    param.result = null
                }
            }
        }
    }

    // AppsFlyer singleton concrete overrides
    runCatching {
        val afClass = XposedHelpers.findClassIfExists("com.appsflyer.AppsFlyerLib", classLoader)
        val instance = afClass?.let { XposedHelpers.callStaticMethod(it, "getInstance") }
        val implClass = instance?.javaClass
        if (implClass != null) {
            val stub = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = null
                }
            }
            XposedBridge.hookAllMethods(implClass, "logEvent", stub)
            XposedBridge.hookAllMethods(implClass, "logLocation", stub)
        }
    }

    // Performance monitoring SDK batch uploads -> true (delivered) so batches aren't queued for retry.
    runCatching {
        ::monitoringBatchSendMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        param.result = true
                    }
                }
            }
        }
    }

    // Performance monitoring SDK internal error reports -> drop.
    runCatching {
        ::monitoringErrorSendMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        param.result = null
                    }
                }
            }
        }
    }

    // AppLog pack send: return HTTP 200 so worker drops the pack without retrying
    runCatching {
        AppLogSendPackFingerprint.hookMethod {
            before { param ->
                param.result = 200
            }
        }
    }

    // AppLog priority uploader: return synthetic 200 success PriorityHttpResponse
    runCatching {
        val responseClass = XposedHelpers.findClassIfExists(
            "com.bytedance.applog.priority.PriorityHttpResponse",
            classLoader,
        )
        AppLogPrioritySendFingerprint.hookMethod {
            before { param ->
                val synthetic = responseClass?.let {
                    runCatching {
                        XposedHelpers.newInstance(it, 200, "", DELIVERED_PRIORITY_DATA)
                    }.getOrNull()
                }
                if (synthetic != null) {
                    param.result = synthetic
                }
            }
        }
    }

    // Install SDK active check: return true so it does not re-fetch app_alert_check
    runCatching {
        InstallActiveCheckFingerprint.hookMethod {
            before { param ->
                param.result = true
            }
        }
    }

    // Orbu SDK log upload -> target app's kotlin.Unit
    runCatching {
        val targetUnit = resolveTargetUnit(classLoader) ?: return@runCatching
        OrbuLogSendFingerprint.hookMethod {
            before { param ->
                param.result = targetUnit
            }
        }
    }

    // Orbu telemetry hosts -> https://localhost/
    runCatching {
        OrbuServerTypeBaseUrlFingerprint.hookMethod {
            after { param ->
                val url = param.result as? String ?: return@after
                val rewritten = sanitizeOrbuUrl(url)
                if (rewritten != url) param.result = rewritten
            }
        }
    }
    runCatching {
        ::orbuServerConfigInits.dexMethodList.forEach { init ->
            runCatching {
                init.hookMethod {
                    before { param ->
                        val url = param.args.getOrNull(1) as? String ?: return@before
                        val rewritten = sanitizeOrbuUrl(url)
                        if (rewritten != url) param.args[1] = rewritten
                    }
                }
            }
        }
    }
}

// --- Safe Browsing CAPTCHA Gate (HushFeed CaptchaGate) ---

private object CaptchaSafetyGate {
    private const val ACCOUNT_ACTIVITY_PREFIX = "com.ss.android.ugc.aweme.account."
    private val ACCOUNT_WORDS = setOf(
        "login", "logout", "signin", "signup", "register", "passport", "sms", "otp",
        "twice", "2fa", "mobile", "phone", "email", "password", "pwd",
    )

    private fun isAccountRoute(value: String?): Boolean {
        if (value.isNullOrEmpty()) return false
        return value.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .any { it in ACCOUNT_WORDS }
    }

    private fun isAccountVerification(activity: Activity?, detail: String?): Boolean {
        if (activity != null && activity.javaClass.name.startsWith(ACCOUNT_ACTIVITY_PREFIX)) {
            return true
        }
        val route = activity?.intent?.dataString
        return isAccountRoute(route) || isAccountRoute(detail)
    }

    fun shouldHide(activity: Activity?, detail: String?): Boolean {
        return !isAccountVerification(activity, detail)
    }
}

private fun refuseBdTuringCallback(callback: Any?) {
    if (callback == null) return
    val invokedTwoArg = runCatching {
        XposedHelpers.callMethod(
            callback,
            "onFail",
            arrayOf<Class<*>>(Int::class.javaPrimitiveType!!, JSONObject::class.java),
            3,
            null,
        )
        true
    }.getOrDefault(false)
    if (invokedTwoArg) return

    val invokedOneArg = runCatching {
        XposedHelpers.callMethod(
            callback,
            "onFail",
            arrayOf<Class<*>>(Int::class.javaPrimitiveType!!),
            3,
        )
        true
    }.getOrDefault(false)
    if (invokedOneArg) return

    // TikTok 48.2.1+: R8 renamed onFail(I)V (e.g. LIZ) while keeping onSuccess(I, JSONObject)V.
    runCatching {
        val methods = callback.javaClass.methods.filter { m ->
            !Modifier.isStatic(m.modifiers) &&
                Modifier.isPublic(m.modifiers) &&
                m.returnType == Void.TYPE
        }
        val hasOnSuccess = methods.any { m ->
            m.name == "onSuccess" &&
                m.parameterTypes.size == 2 &&
                m.parameterTypes[0] == Int::class.javaPrimitiveType &&
                m.parameterTypes[1] == JSONObject::class.java
        }
        if (hasOnSuccess) {
            val singleIntVoid = methods.filter { m ->
                m.parameterTypes.size == 1 && m.parameterTypes[0] == Int::class.javaPrimitiveType
            }
            if (singleIntVoid.size == 1) {
                singleIntVoid.single().invoke(callback, 3)
            }
        }
    }
}

val HideCaptchaPopups = patch(
    name = "Hide CAPTCHA popups",
    description = "Skips browsing CAPTCHA puzzles while preserving sign-in, SMS, and 2FA security checks (HushFeed).",
    use = false,
) {
    runCatching {
        CaptchaPopupFingerprint.hookMethod {
            before { param ->
                val activity = param.args.getOrNull(0) as? Activity
                val riskInfo = param.args.getOrNull(1) as? String
                if (!CaptchaSafetyGate.shouldHide(activity, riskInfo)) return@before
                val callback = param.args.getOrNull(2)
                runCatching { callback?.callMethodOrNull("LIZJ") }
                param.result = null
            }
        }
    }
    runCatching {
        LegacyCaptchaPopupFingerprint.hookMethod {
            before { param ->
                val activity = param.args.getOrNull(0) as? Activity
                if (!CaptchaSafetyGate.shouldHide(activity, null)) return@before
                val callback = param.args.getOrNull(2)
                runCatching { callback?.callMethodOrNull("LIZJ") }
                param.result = null
            }
        }
    }
    runCatching {
        val liveDismissName = runCatching { ::liveHostCaptchaDismissMethod.dexMethod.name }.getOrNull()
        LiveHostCaptchaPopupFingerprint.hookMethod {
            before { param ->
                val activity = param.args.getOrNull(0) as? Activity
                val riskInfo = param.args.getOrNull(1) as? String
                if (!CaptchaSafetyGate.shouldHide(activity, riskInfo)) return@before
                val callback = param.args.getOrNull(2)
                if (callback != null) {
                    if (liveDismissName == null) return@before
                    runCatching { callback.callMethodOrNull(liveDismissName) }
                }
                param.result = null
            }
        }
    }
    runCatching {
        BdTuringCaptchaPopupFingerprint.hookMethod {
            before { param ->
                val activity = param.args.getOrNull(0) as? Activity
                val verifyReq = param.args.getOrNull(1)
                val scene = verifyReq?.callMethodOrNull("LJIIJ") as? String
                // Fail-safe: only hide if scene is readable and not an account check.
                if (scene.isNullOrBlank() || !CaptchaSafetyGate.shouldHide(activity, scene)) return@before
                val callback = param.args.getOrNull(2)
                refuseBdTuringCallback(callback)
                param.result = null
            }
        }
    }
}

// --- Ghost Mode (HushFeed) ---

private fun isStoryAweme(aweme: Any?): Boolean {
    if (aweme == null) return false
    if (aweme.callMethodOrNull("getIsTikTokStory") == true) return true
    val type = (aweme.callMethodOrNull("getAwemeType") as? Number)?.toInt()
        ?: aweme.getIntFieldOrNull("awemeType")
        ?: return false
    return type == 40 || type == 45
}

private val GHOST_NOOP_SENTINEL = Any()
private val REACTIVE_EMPTY_FACTORIES = listOf("empty", "complete", "never")

private fun resolveGhostSilentResult(method: Method, classLoader: ClassLoader): Any? {
    val returnType = method.returnType
    if (returnType == Void.TYPE) return null

    if (returnType == Any::class.java &&
        method.parameterTypes.lastOrNull()?.name == "kotlin.coroutines.Continuation"
    ) {
        return resolveTargetUnit(classLoader) ?: GHOST_NOOP_SENTINEL
    }

    // RxJava types (Observable/Flowable/Maybe.empty, Completable.complete, Single.never).
    for (factoryName in REACTIVE_EMPTY_FACTORIES) {
        val factory = returnType.methods.firstOrNull { m ->
            Modifier.isStatic(m.modifiers) &&
                Modifier.isPublic(m.modifiers) &&
                m.name == factoryName &&
                m.parameterTypes.isEmpty() &&
                returnType.isAssignableFrom(m.returnType)
        }
        if (factory != null) {
            val instance = runCatching { factory.invoke(null) }.getOrNull()
            if (instance != null) return instance
        }
    }

    // Retrofit / TTNet Call interface -> no-op proxy so callers can safely chain enqueue/cancel.
    if (returnType.isInterface &&
        returnType.methods.any { it.name == "enqueue" && it.parameterTypes.size == 1 }
    ) {
        val proxyLoader = returnType.classLoader ?: classLoader
        return runCatching {
            Proxy.newProxyInstance(proxyLoader, arrayOf(returnType)) { proxy, m, args ->
                when (m.name) {
                    "toString" -> "GhostModeNoOpCall"
                    "hashCode" -> System.identityHashCode(proxy)
                    "equals" -> proxy === args?.getOrNull(0)
                    "isCanceled", "isExecuted" -> true
                    "clone" -> proxy
                    "enqueue", "cancel" -> null
                    else -> when (m.returnType) {
                        Boolean::class.javaPrimitiveType -> false
                        Int::class.javaPrimitiveType -> 0
                        Long::class.javaPrimitiveType -> 0L
                        else -> null
                    }
                }
            }
        }.getOrDefault(GHOST_NOOP_SENTINEL)
    }

    // Fail-safe: never fabricate null for an unknown non-void reactive return type.
    return GHOST_NOOP_SENTINEL
}

private fun hookGhostReporter(
    method: Method,
    classLoader: ClassLoader,
    rxSingletonProvider: () -> Any? = { null },
) {
    var mode = "direct"
    var silent = resolveGhostSilentResult(method, classLoader)
    if (silent === GHOST_NOOP_SENTINEL) {
        val fallback = runCatching { rxSingletonProvider() }.getOrNull()
        if (fallback != null && method.returnType.isInstance(fallback)) {
            silent = fallback
            mode = "rx-singleton:${fallback.javaClass.name}"
        }
    }
    if (silent === GHOST_NOOP_SENTINEL) {
        XposedBridge.log(
            "NexAlloy GhostMode: skipped ${method.declaringClass.name}.${method.name} -> ${method.returnType.name} (no silent result)",
        )
        return
    }
    method.hookMethod {
        before { param ->
            param.result = silent
        }
    }
    XposedBridge.log(
        "NexAlloy GhostMode: hooked ${method.declaringClass.name}.${method.name} -> ${method.returnType.name} ($mode)",
    )
}

val GhostMode = patch(
    name = "Ghost mode",
    description = "Hides story views, profile visits, typing indicators, and online activity status (HushFeed).",
    use = false,
) {
    runCatching {
        val storyMethods = ::storyViewReporters.dexMethodList
        if (storyMethods.isEmpty()) {
            XposedBridge.log("NexAlloy GhostMode: storyViewReporters matched 0 methods")
        }
        storyMethods.forEach { method ->
            runCatching {
                hookGhostReporter(method.toMethod(), classLoader) {
                    if (method.name == "reportStoryViewed") {
                        ::storyViewSilentField.field.apply { isAccessible = true }.get(null)
                    } else {
                        null
                    }
                }
            }.onFailure { err ->
                XposedBridge.log("NexAlloy GhostMode: failed story hook ${method.className}.${method.name}${method.methodSign}: ${err.message}")
            }
        }
    }
    runCatching {
        val profileMethods = ::profileViewReporters.dexMethodList
        if (profileMethods.isEmpty()) {
            XposedBridge.log("NexAlloy GhostMode: profileViewReporters matched 0 methods")
        }
        profileMethods.forEach { method ->
            runCatching {
                hookGhostReporter(method.toMethod(), classLoader) {
                    ::profileViewSilentField.field.apply { isAccessible = true }.get(null)
                }
            }.onFailure { err ->
                XposedBridge.log("NexAlloy GhostMode: failed profile hook ${method.className}.${method.name}${method.methodSign}: ${err.message}")
            }
        }
    }
    runCatching {
        ::typingStatusReporters.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        param.result = null
                    }
                }
            }
        }
    }
    // Block story play stats (/aweme/v1/aweme/stats/) while letting normal feed videos report.
    runCatching {
        AwemeStatsSenderFingerprint.hookMethod {
            before { param ->
                val aweme = param.args.getOrNull(4)
                if (isStoryAweme(aweme)) {
                    param.result = null
                }
            }
        }
    }
    // Hide online activity status ("Active now" green dot).
    listOf(
        OnlineStatusRegularReportFingerprint,
        OnlineStatusIrregularReportFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    param.result = null
                }
            }
        }
    }
}

// --- Hide Read Receipts (HushFeed) ---

private fun isReadReceiptRequest(requestBody: Any?): Boolean {
    if (requestBody == null) return false
    return requestBody.getObjectFieldOrNull("mark_conversation_read_body") != null ||
        requestBody.getObjectFieldOrNull("batch_mark_read_body") != null
}

val HideReadReceipts = patch(
    name = "Hide read receipts",
    description = "Stops TikTok from telling others you read their messages while keeping local unread badges cleared (HushFeed).",
    use = false,
) {
    runCatching {
        ::chatRequestSendMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    before { param ->
                        if (isReadReceiptRequest(param.args.getOrNull(1))) {
                            param.result = 0L
                        }
                    }
                }
            }
        }
    }
    runCatching {
        ChatRequestSendWithHeadersFingerprint.hookMethod {
            before { param ->
                if (isReadReceiptRequest(param.args.getOrNull(1))) {
                    param.result = null
                }
            }
        }
    }
    runCatching {
        val targetUnit = resolveTargetUnit(classLoader) ?: return@runCatching
        GreetingCardOpenedSendFingerprint.hookMethod {
            before { param ->
                param.result = targetUnit
            }
        }
    }
}
