package io.github.nexalloy.hxreborn.morphe.tradingview

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.hookMethod
import io.github.nexalloy.patch
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicInteger

private object ChartRefreshState {
    val holdMillis = AtomicInteger(0)
}

private val BLOCKED_ANALYTICS_HOSTS = setOf(
    "telemetry.tradingview.com",
    "snowplow-pixel.tradingview.com",
)

private val HIDDEN_WATCHLIST_BANNER_NAMES = setOf(
    "GoProWatchlistBanner",
    "BlackFridayTeaserHeader",
    "PromoHeader",
    "PromoFooter",
    "EarlyBirdHeader",
    "RafHeader",
)

private fun resolveTargetUnitInstance(classLoader: ClassLoader, resolver: () -> java.lang.reflect.Field): Any? =
    runCatching {
        resolver().apply { isAccessible = true }.get(null)
    }.getOrNull() ?: runCatching {
        val unitClass = classLoader.loadClass("kotlin.Unit")
        unitClass.declaredFields.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.type == unitClass
        }?.apply { isAccessible = true }?.get(null)
    }.getOrNull()

val UnlockChartFeatures = patch(
    name = "Unlock chart features",
    description = "Unlocks 8-chart layouts, >3 indicators per chart, local intraday bar replay, and extra chart types. Alerts, watchlists, profile indicators, and 1s/tick intervals stay server-limited.",
) {
    runCatching {
        val isSupported = ::documentStartSupportedMethod.dexMethod.toMethod()
            .apply { isAccessible = true }
        val getProvider = ::webViewProviderGetterMethod.dexMethod.toMethod()
            .apply { isAccessible = true }
        val boundaryClass = classLoader.loadClass(BOUNDARY_INTERFACE_CLASS)
        val addJs = boundaryClass.getMethod(
            "addDocumentStartJavaScript",
            String::class.java,
            Array<String>::class.java,
        )
        val initTarget = ::webViewInitMethod.dexMethod
        val origins = arrayOf("*")

        ::webViewInitMethod.hookMethod {
            after { param ->
                val webView = param.args[0] as? WebView ?: return@after
                runCatching {
                    val supported = isSupported.invoke(null, "DOCUMENT_START_SCRIPT") as? Boolean == true
                    if (!supported) {
                        XposedBridge.log("NexAlloy: TradingView UnlockChartFeatures skipped (DOCUMENT_START_SCRIPT unsupported)")
                        return@after
                    }
                    val wrapper = getProvider.invoke(null, webView) ?: return@after
                    val boundaryField = wrapper.javaClass.declaredFields.firstOrNull {
                        boundaryClass.isAssignableFrom(it.type)
                    }?.apply { isAccessible = true } ?: return@after
                    val boundary = boundaryField.get(wrapper) ?: return@after
                    val holdMs = ChartRefreshState.holdMillis.get()
                    val script = if (holdMs > 0) {
                        "window.hxChartRefreshMs=$holdMs;\n$TRADINGVIEW_PLAN_LIMITS_JS"
                    } else {
                        TRADINGVIEW_PLAN_LIMITS_JS
                    }
                    addJs.invoke(boundary, script, origins)
                }.onFailure {
                    XposedBridge.log("NexAlloy: TradingView UnlockChartFeatures inject failed (${it.message})")
                }
            }
        }
        XposedBridge.log("NexAlloy: TradingView UnlockChartFeatures hooked ${initTarget.className}->${initTarget.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView UnlockChartFeatures failed (${it.message})")
    }
}

private fun chartRefreshPatch(seconds: Int) = patch(
    name = "Limit chart refresh to ${seconds}s",
    description = "Throttles live chart updates to every $seconds seconds to reduce CPU and battery use. Requires Unlock chart features; longest enabled limit wins.",
    use = false,
) {
    val ms = seconds * 1000
    val effective = ChartRefreshState.holdMillis.accumulateAndGet(ms) { a, b -> maxOf(a, b) }
    XposedBridge.log("NexAlloy: TradingView ChartRefresh requested ${ms}ms (effective=${effective}ms)")
}

val ChartRefresh2s = chartRefreshPatch(2)
val ChartRefresh5s = chartRefreshPatch(5)
val ChartRefresh10s = chartRefreshPatch(10)

val HideAds = patch(
    name = "Hide ads",
    description = "Hides ads and upgrade cards in the Ideas and Community feeds.",
) {
    runCatching {
        val target = ::areAdsAvailableMethod.dexMethod
        ::areAdsAvailableMethod.hookMethod {
            before { param ->
                param.result = false
            }
        }
        XposedBridge.log("NexAlloy: TradingView HideAds hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideAds failed (${it.message})")
    }
}

val HideUpgradePromotions = patch(
    name = "Hide upgrade promotions",
    description = "Hides Upgrade buttons, paywalls, fullscreen sale offers, and watchlist promo banners.",
) {
    runCatching {
        val target = ::paywallPushMethod.dexMethod
        val unitInstance = resolveTargetUnitInstance(classLoader) { ::targetKotlinUnitField.field }
        if (unitInstance == null) {
            XposedBridge.log("NexAlloy: TradingView PaywallPush skipped (target kotlin.Unit not resolved)")
        } else {
            ::paywallPushMethod.hookMethod {
                before { param ->
                    param.result = unitInstance
                }
            }
            XposedBridge.log("NexAlloy: TradingView PaywallPush hooked ${target.className}->${target.name}()")
        }
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView PaywallPush failed (${it.message})")
    }

    runCatching {
        val target = ::goProDispatchActionMethod.dexMethod
        ::goProDispatchActionMethod.hookMethod {
            before { param ->
                param.result = null
            }
        }
        XposedBridge.log("NexAlloy: TradingView GoProDispatch hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView GoProDispatch failed (${it.message})")
    }

    runCatching {
        val target = ::fullscreenSalePromoMethod.dexMethod
        ::fullscreenSalePromoMethod.hookMethod {
            before { param ->
                param.result = null
            }
        }
        XposedBridge.log("NexAlloy: TradingView FullscreenPromo hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView FullscreenPromo failed (${it.message})")
    }

    runCatching {
        val target = ::upgradeButtonParamsFlowMethod.dexMethod
        val flowFactory = ::mutableStateFlowFactoryMethod.dexMethod.toMethod()
            .apply { isAccessible = true }
        val emptyFlow = flowFactory.invoke(null, null as Any?)
        if (emptyFlow == null) {
            XposedBridge.log("NexAlloy: TradingView UpgradeButton skipped (MutableStateFlow returned null)")
        } else {
            ::upgradeButtonParamsFlowMethod.hookMethod {
                before { param ->
                    param.result = emptyFlow
                }
            }
            XposedBridge.log(
                "NexAlloy: TradingView UpgradeButton hooked ${target.className}->${target.name}() via ${flowFactory.declaringClass.name}.${flowFactory.name}",
            )
        }
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView UpgradeButton failed (${it.message})")
    }

    runCatching {
        val target = ::watchlistBannerUpdateMethod.dexMethod
        ::watchlistBannerUpdateMethod.hookMethod {
            before { param ->
                val banner = param.args[0] ?: return@before
                if (banner.javaClass.simpleName in HIDDEN_WATCHLIST_BANNER_NAMES) {
                    param.args[0] = null
                }
            }
        }
        XposedBridge.log("NexAlloy: TradingView WatchlistBanner hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView WatchlistBanner failed (${it.message})")
    }
}

val DisableAnalytics = patch(
    name = "Disable analytics",
    description = "Disables NetworkTelemetry, Snowplow, AnalyticsServiceImpl inputs, and blocks telemetry hosts in chart WebViews.",
) {
    runCatching {
        val target = ::networkTelemetryInitMethod.dexMethod
        ::networkTelemetryInitMethod.hookMethod {
            before { param ->
                param.result = null
            }
        }
        XposedBridge.log("NexAlloy: TradingView NetworkTelemetry hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView NetworkTelemetry failed (${it.message})")
    }

    runCatching {
        val target = ::snowPlowInitMethod.dexMethod
        ::snowPlowInitMethod.hookMethod {
            before { param ->
                param.result = null
            }
        }
        XposedBridge.log("NexAlloy: TradingView SnowPlow hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView SnowPlow failed (${it.message})")
    }

    runCatching {
        val target = ::analyticsServiceCtorMethod.dexMethod
        ::analyticsServiceCtorMethod.hookMethod {
            before { param ->
                param.args[0] = emptySet<Any>()
            }
        }
        XposedBridge.log("NexAlloy: TradingView AnalyticsService hooked ${target.className}.<init>()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView AnalyticsService failed (${it.message})")
    }

    runCatching {
        val clientClass = classLoader.loadClass(::chartWebViewClientFinishedMethod.dexMethod.className)
        val interceptMethod: Method = runCatching {
            clientClass.getDeclaredMethod(
                "shouldInterceptRequest",
                WebView::class.java,
                WebResourceRequest::class.java,
            )
        }.getOrElse {
            WebViewClient::class.java.getDeclaredMethod(
                "shouldInterceptRequest",
                WebView::class.java,
                WebResourceRequest::class.java,
            )
        }
        val onlyClientSubclass = interceptMethod.declaringClass != clientClass
        interceptMethod.hookMethod {
            before { param ->
                if (onlyClientSubclass && !clientClass.isInstance(param.thisObject)) return@before
                val req = param.args.getOrNull(1) as? WebResourceRequest ?: return@before
                val host = req.url?.host?.lowercase() ?: return@before
                if (host in BLOCKED_ANALYTICS_HOSTS) {
                    param.result = WebResourceResponse(
                        null,
                        null,
                        204,
                        "No Content",
                        emptyMap(),
                        null,
                    )
                }
            }
        }
        XposedBridge.log(
            "NexAlloy: TradingView WebAnalytics hooked ${interceptMethod.declaringClass.name}.shouldInterceptRequest (scoped=$onlyClientSubclass)",
        )
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView WebAnalytics failed (${it.message})")
    }
}

val SkipChartTour = patch(
    name = "Skip chart tour",
    description = "Skips the chart toolbar tutorial overlay for new and updated users.",
) {
    runCatching {
        val target = ::chartTutorialOpenMethod.dexMethod
        ::chartTutorialOpenMethod.hookMethod {
            before { param ->
                param.result = null
            }
        }
        XposedBridge.log("NexAlloy: TradingView SkipChartTour hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView SkipChartTour failed (${it.message})")
    }
}

val SkipSignUp = patch(
    name = "Skip sign-up screen",
    description = "Opens the app without requiring sign-in; you can sign in later from the Menu tab.",
) {
    runCatching {
        val target = ::onboardingNeedShowMethod.dexMethod
        ::onboardingNeedShowMethod.hookMethod {
            before { param ->
                param.result = java.lang.Boolean.FALSE
            }
        }
        XposedBridge.log("NexAlloy: TradingView SkipSignUp hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView SkipSignUp failed (${it.message})")
    }
}

val ShowUltimateBadge = patch(
    name = "Show Ultimate badge",
    description = "Displays the Ultimate badge next to your username (cosmetic only; unlocks nothing).",
    use = false,
) {
    runCatching {
        val target = ::currentUserBadgeMethod.dexMethod
        val planClass = classLoader.loadClass(PRO_BADGE_PLAN_CLASS)
        val ultimatePlan = planClass.getField("ULTIMATE").get(null)
            ?: error("ProBadgePlan.ULTIMATE was null")
        val proUserClass = classLoader.loadClass(PRO_USER_BADGE_CLASS)
        val proUserCtor = proUserClass.getConstructor(planClass, Boolean::class.javaPrimitiveType)
        val ultimateBadge = proUserCtor.newInstance(ultimatePlan, false)

        ::currentUserBadgeMethod.hookMethod {
            before { param ->
                param.result = ultimateBadge
            }
        }
        XposedBridge.log("NexAlloy: TradingView ShowUltimateBadge hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView ShowUltimateBadge failed (${it.message})")
    }
}
