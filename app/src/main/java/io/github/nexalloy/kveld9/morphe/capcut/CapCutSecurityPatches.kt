package io.github.nexalloy.kveld9.morphe.capcut

import android.app.Activity
import android.net.Uri
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import io.github.nexalloy.callMethod
import io.github.nexalloy.patch
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections

private const val UNSAFE_MODAL_MARKER = "unsafe_pkg_modal"
private const val TEMPLATE_PORTAL_URL =
    "capcut://lynxview?channel=image_lynx_template_portal&bundle=template.js"

private fun redirectUnsafeModal(activity: Activity?) {
    val intent = activity?.intent ?: return
    val uriStr = intent.data?.toString() ?: return
    if (uriStr.contains(UNSAFE_MODAL_MARKER)) {
        intent.data = Uri.parse(TEMPLATE_PORTAL_URL)
    }
}

val SkipUnsafePackageWarning = patch(
    name = "Skip Unsafe-Package Warning",
    description = "Redirects the unsafe-package security modal to the template portal instead of blocking CapCut.",
) {
    runCatching {
        LynxSchemaConfigInitFingerprint.hookMethod {
            after { param ->
                val target = param.thisObject ?: return@after
                var cls: Class<*>? = target.javaClass
                while (cls != null && cls != Any::class.java) {
                    for (field in cls.declaredFields) {
                        if (field.type == String::class.java) {
                            runCatching {
                                field.isAccessible = true
                                val current = field.get(target) as? String
                                if (current != null && current.contains(UNSAFE_MODAL_MARKER)) {
                                    field.set(target, TEMPLATE_PORTAL_URL)
                                }
                            }
                        }
                    }
                    cls = cls.superclass
                }
            }
        }
    }

    listOf(
        DeeplinkActivityOnCreateFingerprint,
        LynxActivityOnCreateFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    redirectUnsafeModal(param.thisObject as? Activity)
                }
            }
        }
    }
}

private fun resolveTargetUnit(classLoader: ClassLoader): Any? = runCatching {
    val unitClass = classLoader.loadClass("kotlin.Unit")
    unitClass.declaredFields.firstOrNull {
        Modifier.isStatic(it.modifiers) && it.type == unitClass
    }?.apply { isAccessible = true }?.get(null)
}.getOrNull()

private fun passthroughIntercept(param: XC_MethodHook.MethodHookParam) {
    val chain = param.args.getOrNull(0) ?: return
    try {
        val request = chain.callMethod("request")
        param.result = chain.callMethod("proceed", request)
    } catch (t: Throwable) {
        param.throwable = when {
            t is InvocationTargetException -> t.targetException ?: t
            t is Error && t.javaClass.simpleName == "InvocationTargetError" -> t.cause ?: t
            else -> t
        }
    }
}

val BypassAntiHookChecks = patch(
    name = "Bypass Anti-Hook & Cracking Checks",
    description = "Disables Godzilla hook detection, CrackingInterceptor dialogs/verdicts, PGL tamper checks, and forced update gates.",
) {
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val targetUnit = resolveTargetUnit(classLoader)
    val returnUnit = targetUnit?.let { XC_MethodReplacement.returnConstant(it) }

    listOf(
        GodzillaHookedTagFingerprint,
        PglSignatureCheckFingerprint,
        VersionUpdateGateFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }

    listOf(
        CrackingVerdictPersistFingerprint,
        JniToastShowApkErrorFingerprint,
        PglSignatureValidateFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(XC_MethodReplacement.DO_NOTHING) }
    }

    if (returnUnit != null) {
        listOf(
            CrackingDialogRenderFingerprint,
            PainterInjectSignatureBlFingerprint,
            PainterInitReportFingerprint,
        ).forEach { fp ->
            runCatching { fp.hookMethod(returnUnit) }
        }
    }

    runCatching {
        TemplateFeedCrackingInterceptFingerprint.hookMethod {
            before(::passthroughIntercept)
        }
    }
}

private val TELEMETRY_LIFECYCLE_NAMES = setOf(
    "onCreate", "onStart", "onResume", "onPause", "onStop", "onDestroy",
    "onReceive", "onBind", "onStartCommand", "attachBaseContext",
)

private val TELEMETRY_CALLBACK_TOKENS = listOf(
    "Callback", "Listener", "Continuation", "Observer", "Handler",
)

private fun Method.hasCallbackParam(): Boolean =
    parameterTypes.any { type ->
        val name = type.name
        TELEMETRY_CALLBACK_TOKENS.any { token -> name.contains(token, ignoreCase = true) }
    }

private fun Method.isSafeVoidDispatcher(): Boolean {
    if (Modifier.isAbstract(modifiers) || Modifier.isNative(modifiers)) return false
    if (returnType != Void.TYPE) return false
    if (name in TELEMETRY_LIFECYCLE_NAMES) return false
    return !hasCallbackParam()
}

private fun Method.isSafeBooleanDispatcher(): Boolean {
    if (Modifier.isAbstract(modifiers) || Modifier.isNative(modifiers)) return false
    if (returnType != java.lang.Boolean.TYPE) return false
    return !hasCallbackParam()
}

private val TELEMETRY_DISPATCHER_CLASSES = listOf(
    "com.vega.launcher.report.AppsFlyerAnalytics",
    "com.bytedance.apm.ApmAgent",
    "com.bytedance.apm6.commonevent.CommonEventDeliverer",
    "com.bytedance.apm6.consumer.slardar.LogReporter",
    "com.vega.report.ReportManagerWrapper",
    "com.vega.report.Reporter",
    "com.bytedance.geckox.statistic.UploadStatistic",
    "com.bytedance.pitaya.api.PitayaApplogProxy",
    "com.bytedance.pitaya.cep_engine.CepEngineManager",
    "com.bytedance.bdturing.EventReport",
    "com.bytedance.bdturing.EventClient",
    "com.bytedance.ug.cloud.HttpEventUploader",
)

val BlockTelemetry = patch(
    name = "Block Telemetry & Trackers",
    description = "Neutralizes AppMeasurement, AppsFlyer, AppLog, APM/Slardar, Gecko, Pitaya, BDTuring, and UserGrowth event dispatchers.",
) {
    runCatching {
        AppMeasurementLogEventFingerprint.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }

    runCatching {
        TempStaticsNetInterceptorFingerprint.hookMethod {
            before(::passthroughIntercept)
        }
    }

    TELEMETRY_DISPATCHER_CLASSES.forEach { className ->
        runCatching {
            val cls = XposedHelpers.findClassIfExists(className, classLoader) ?: return@runCatching
            cls.declaredMethods.forEach { method ->
                if (method.isSafeVoidDispatcher()) {
                    runCatching { XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING) }
                }
            }
        }
    }

    runCatching {
        val cls = XposedHelpers.findClassIfExists("com.bytedance.applog.AppLogInstance", classLoader)
            ?: return@runCatching
        cls.declaredMethods.forEach { method ->
            if ((method.name.startsWith("onEvent") || method.name.contains("event", ignoreCase = true)) &&
                method.isSafeVoidDispatcher()
            ) {
                runCatching { XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING) }
            }
        }
    }

    runCatching {
        ::appsFlyerDataflowMethods.dexMethodList.forEach { dexMethod ->
            runCatching {
                val method = dexMethod.toMethod()
                when {
                    method.isSafeVoidDispatcher() ->
                        XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                    method.isSafeBooleanDispatcher() ->
                        XposedBridge.hookMethod(method, XC_MethodReplacement.returnConstant(false))
                }
            }
        }
    }

    runCatching {
        ::appLogEventMethods.dexMethodList.forEach { dexMethod ->
            runCatching {
                val method = dexMethod.toMethod()
                if (method.isSafeVoidDispatcher()) {
                    XposedBridge.hookMethod(method, XC_MethodReplacement.DO_NOTHING)
                }
            }
        }
    }
}

private fun createBillingUnavailableResult(classLoader: ClassLoader): Any? = runCatching {
    val resultCls = XposedHelpers.findClass("com.android.billingclient.api.BillingResult", classLoader)
    val builder = XposedHelpers.callStaticMethod(resultCls, "newBuilder")
    XposedHelpers.callMethod(builder, "setResponseCode", 3) // BillingResponseCode.BILLING_UNAVAILABLE
    XposedHelpers.callMethod(builder, "build")
}.getOrElse {
    listOf(
        "com.android.billingclient.api.zzdh",
        "com.android.billingclient.api.zzdb",
    ).firstNotNullOfOrNull { clsName ->
        runCatching {
            val cls = XposedHelpers.findClass(clsName, classLoader)
            XposedHelpers.getStaticObjectField(cls, "b")
        }.getOrNull()
    }
}

val DisableBilling = patch(
    name = "Disable CapCut Billing",
    description = "Makes Google Play Billing report BILLING_UNAVAILABLE so CapCut falls back cleanly without Google Play.",
    use = false,
) {
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    runCatching {
        ::billingLaunchFlowMethod.hookMethod {
            before { param ->
                val unavailable = createBillingUnavailableResult(classLoader) ?: return@before
                param.result = unavailable
            }
        }
    }

    runCatching {
        ::billingIsFeatureSupportedMethod.hookMethod {
            before { param ->
                val unavailable = createBillingUnavailableResult(classLoader) ?: return@before
                param.result = unavailable
            }
        }
    }

    runCatching {
        ::billingStartConnectionMethod.hookMethod {
            before { param ->
                val listener = param.args.getOrNull(0)
                val listenerCls = (param.method as? Method)?.parameterTypes?.getOrNull(0)
                val unavailable = createBillingUnavailableResult(classLoader)
                if (listener != null && listenerCls != null && listenerCls.isInstance(listener) && unavailable != null) {
                    runCatching {
                        val callback = listenerCls.methods.singleOrNull {
                            it.returnType == Void.TYPE &&
                                it.parameterTypes.size == 1 &&
                                it.parameterTypes[0].name == "com.android.billingclient.api.BillingResult"
                        }
                        callback?.invoke(listener, unavailable)
                    }
                }
                param.result = null
            }
        }
    }

    runCatching {
        ::billingQueryPurchasesMethod.hookMethod {
            before { param ->
                val listener = param.args.getOrNull(1)
                val listenerCls = (param.method as? Method)?.parameterTypes?.getOrNull(1)
                val unavailable = createBillingUnavailableResult(classLoader)
                if (listener != null && listenerCls != null && listenerCls.isInstance(listener) && unavailable != null) {
                    runCatching {
                        val callback = listenerCls.methods.singleOrNull {
                            it.returnType == Void.TYPE &&
                                it.parameterTypes.size == 2 &&
                                it.parameterTypes[0].name == "com.android.billingclient.api.BillingResult" &&
                                List::class.java.isAssignableFrom(it.parameterTypes[1])
                        }
                        callback?.invoke(listener, unavailable, Collections.emptyList<Any>())
                    }
                }
                param.result = null
            }
        }
    }

    listOf(
        BillingClientIsReadyFingerprint,
        GoogleBillingIsSupportGooglePayFingerprint,
        GoogleIapExternalIsSupportGooglePayFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }

    runCatching {
        val resultCls = XposedHelpers.findClassIfExists(
            "com.bytedance.pipo.service.manager.iap.IapChannelSupportResult",
            classLoader,
        ) ?: return@runCatching
        val ctor = resultCls.getDeclaredConstructor(
            Boolean::class.javaPrimitiveType,
            Integer::class.java,
        ).apply { isAccessible = true }
        val unsupported = ctor.newInstance(false, null)
        GoogleBillingCheckSupportFingerprint.hookMethod(
            XC_MethodReplacement.returnConstant(unsupported),
        )
    }
}
