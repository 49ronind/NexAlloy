package io.github.nexalloy.hxreborn.morphe.tradingview

import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.query.enums.StringMatchType

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE
private const val WEBVIEW_SESSION_PKG = "com.tradingview.tradingviewapp.webview.engine.impl.session"
private const val LEGACY_WEBVIEW_PKG = "com.tradingview.tradingviewapp.core.js.standartwebview"
private const val ADS_ENTITY = "com.tradingview.tradingviewapp.feature.ads.impl.entity.AdsInitializationEntity"
private const val PAYWALL_SERVICE = "com.tradingview.tradingviewapp.paywalls.impl.service.PaywallServiceImpl"
private const val LEGACY_PAYWALL_DELEGATE = "com.tradingview.paywalls.impl.service.PaywallEventsDelegate"
private const val GOPRO_INTERACTOR = "com.tradingview.tradingviewapp.gopro.impl.core.interactor.GoProTypeInteractorImpl"
private const val FORCE_PROMO = "com.tradingview.tradingviewapp.gopro.impl.promo.ForcePromoInteractorImpl"
private const val UPGRADE_PARAMS = "com.tradingview.tradingviewapp.gopro.impl.upgradebutton.UpgradeParamsInteractorImpl"
private const val PROFILE_BANNER_VM = "com.tradingview.tradingviewapp.gopro.impl.profilebanner.GoProProfileBannerWidgetViewModel"
private const val WATCHLIST_BANNER_SERVICE = "com.tradingview.tradingviewapp.watchlist.impl.module.symbols.service.WatchlistBannerServiceImpl"
private const val NETWORK_TELEMETRY = "com.tradingview.tradingviewapp.plugin.telemetry.interactor.NetworkTelemetryInteractorImpl"
private const val ANALYTICS_SERVICE = "com.tradingview.tradingviewapp.feature.analytics.impl.services.AnalyticsServiceImpl"
private const val CHART_TUTORIAL = "com.tradingview.tradingviewapp.feature.chart.impl.module.chart.view.ChartTutorialDelegate"
private const val ONBOARDING_INTERACTOR = "com.tradingview.tradingviewapp.feature.onboarding.impl.interactor.OnboardingAvailabilityInteractorImpl"
private const val CURRENT_USER = "com.tradingview.tradingviewapp.feature.profile.api.user.CurrentUser"
private const val BOTTOM_TAB_VIEW = "com.tradingview.tradingviewapp.core.view.custom.BottomTabView"
private const val MENU_MAPPER = "com.tradingview.tradingviewapp.feature.menu.impl.presenter.mapper.MenuSectionStateMapper"
private const val SOCIAL_DELEGATE = "com.tradingview.tradingviewapp.symbol.curtain.impl.symbol.view.delegate.SocialContentDelegate"
private const val CHIP_TAB_LAYOUT = "com.tradingview.tradingviewapp.core.view.custom.chip.tab.ChipTabLayout"
private const val WATCHLIST_PKG = "com.tradingview.tradingviewapp.watchlist.impl.module.symbols"
private const val WATCHLIST_PRESENTER = "$WATCHLIST_PKG.presenter.WatchlistPresenter"
private const val WATCHLIST_CHIP = "$WATCHLIST_PKG.view.WatchlistChip"
private const val WATCHLIST_FRAGMENT = "$WATCHLIST_PKG.view.WatchlistFragment"
private const val CHIPS_VIEW_UTILS = "com.tradingview.tradingviewapp.chips.ChipsViewUtils"
private const val FEATURE_TOGGLES = "com.tradingview.tradingviewapp.plugin.remoteconfig.impl.interactor.FeatureTogglesInteractorImpl"
private const val MARKET_BLOCK_BUILDER = "com.tradingview.tradingviewapp.feature.market.module.feed.model.ui.MarketUIBlockBuilderKt"
private const val MARKET_FRAGMENT = "com.tradingview.tradingviewapp.feature.market.module.feed.view.MarketFragment"
private const val TRADING_BUTTON_VIEW = "com.tradingview.tradingviewapp.sheet.more.view.TradingButtonView"
private const val SYMBOL_TRADE_BUTTON = "com.tradingview.tradingviewapp.symbol.curtain.impl.symbol.view.maincontent.content.tradebutton.SymbolScreenTradingButtonViewKt"
private const val PANEL_BUTTON_ITEM = "com.tradingview.tradingviewapp.feature.chart.impl.module.chart.presenter.nativepanel.ChartNativePanelPresentationButtonItem"

internal const val PRO_USER_BADGE_CLASS = "com.tradingview.tradingviewapp.feature.profile.model.user.UserBadgeType\$ProUser"
internal const val PRO_BADGE_PLAN_CLASS = "com.tradingview.tradingviewapp.feature.profile.model.user.ProBadgePlan"
internal const val BOTTOM_TABS_CLASS = "com.tradingview.tradingviewapp.core.base.model.BottomTabs"
internal const val REFER_FRIEND_CLASS = "com.tradingview.tradingviewapp.feature.menu.impl.state.MenuItem\$ReferFriend"
internal const val RATE_US_CLASS = "com.tradingview.tradingviewapp.feature.menu.impl.state.MenuItem\$RateUs"
internal const val ADD_LIST_CHIP_CLASS = "com.tradingview.tradingviewapp.chips.Chip\$AddListChip"
internal const val BOUNDARY_INTERFACE_CLASS = "org.chromium.support_lib_boundary.WebViewProviderBoundaryInterface"

// Kotlin Unit may be R8-obfuscated (e.g. qob.a in 1.20.89.0). Discover via toString() == "kotlin.Unit".
internal val targetKotlinUnitField = findFieldDirect {
    val candidates = findMethod {
        matcher {
            name = "toString"
            returnType = "java.lang.String"
            paramCount(0)
            addUsingString("kotlin.Unit", StringMatchType.Equals)
        }
    }.mapNotNull { it.declaredClass }
        .distinctBy { it.descriptor }
        .mapNotNull { cls ->
            if (cls.fields.any { (it.accessFlags and DexAccessFlags.STATIC) == 0 }) return@mapNotNull null
            cls.fields.singleOrNull { f ->
                (f.accessFlags and DexAccessFlags.STATIC) != 0 && f.typeName == cls.name
            }
        }
    candidates.singleOrNull() ?: error("TradingView kotlin.Unit singleton field not found (${candidates.size})")
}

// 1. Unlock Chart Features (WebView document-start JS injection)
internal val webViewInitMethod = findMethodDirect {
    val modern = findMethod {
        searchPackages(WEBVIEW_SESSION_PKG)
        matcher {
            declaredClass("$WEBVIEW_SESSION_PKG.WebViewSessionBuilderImpl")
            name = "initWebView"
            paramCount(1)
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    if (modern.size == 1) return@findMethodDirect modern.single()

    findMethod {
        searchPackages(LEGACY_WEBVIEW_PKG)
        matcher {
            declaredClass("$LEGACY_WEBVIEW_PKG.WebViewSessionBuilder")
            name = "initWebView"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView initWebView method not found")
}

internal val documentStartSupportedMethod = findMethodDirect {
    val addScript = findMethod {
        searchPackages(WEBVIEW_SESSION_PKG)
        matcher {
            declaredClass("$WEBVIEW_SESSION_PKG.WebViewSessionImpl")
            name = "addDocumentStartScript"
            addUsingString("DOCUMENT_START_SCRIPT", StringMatchType.Equals)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView addDocumentStartScript method not found")

    addScript.invokes.singleOrNull { m ->
        (m.accessFlags and DexAccessFlags.STATIC) != 0 &&
            m.returnTypeName == "boolean" &&
            m.paramTypeNames == listOf("java.lang.String")
    } ?: error("TradingView DOCUMENT_START_SCRIPT feature check not found")
}

internal val webViewProviderGetterMethod = findMethodDirect {
    val addScript = findMethod {
        searchPackages(WEBVIEW_SESSION_PKG)
        matcher {
            declaredClass("$WEBVIEW_SESSION_PKG.WebViewSessionImpl")
            name = "addDocumentStartScript"
            addUsingString("DOCUMENT_START_SCRIPT", StringMatchType.Equals)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView addDocumentStartScript method not found")

    addScript.invokes.singleOrNull { m ->
        (m.accessFlags and DexAccessFlags.STATIC) != 0 &&
            m.paramTypeNames == listOf("android.webkit.WebView")
    } ?: error("TradingView WebViewProvider getter not found")
}

// 2. Hide Ads
internal val areAdsAvailableMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(ADS_ENTITY)
            name = "areAdsAvailable"
            returnType = "boolean"
            paramCount(4)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView areAdsAvailable method not found")
}

// 3. Hide Upgrade Promotions
internal val paywallPushMethod = findMethodDirect {
    val modern = findMethod {
        matcher {
            declaredClass(PAYWALL_SERVICE)
            name = "push"
            returnType = "java.lang.Object"
            paramCount(4)
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    if (modern.size == 1) return@findMethodDirect modern.single()

    findMethod {
        matcher {
            declaredClass(LEGACY_PAYWALL_DELEGATE)
            name = "push"
            returnType = "java.lang.Object"
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView paywall push method not found")
}

internal val goProDispatchActionMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(GOPRO_INTERACTOR)
            name = "dispatchAction"
            returnType = "void"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView dispatchAction method not found")
}

internal val fullscreenSalePromoMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(FORCE_PROMO)
            name = "getForcePromoRoundOrNull"
            returnType = "java.lang.Object"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView getForcePromoRoundOrNull method not found")
}

internal val upgradeButtonParamsFlowMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(UPGRADE_PARAMS)
            name = "getParamsFlow"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView getParamsFlow method not found")
}

// Discover R8-obfuscated MutableStateFlow(Object) factory (e.g. pn2.a in 1.20.89.0) from ProfileBannerVM.<init>.
internal val mutableStateFlowFactoryMethod = findMethodDirect {
    val vmCtors = findMethod {
        matcher {
            declaredClass(PROFILE_BANNER_VM)
            name = "<init>"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }

    val candidates = vmCtors.flatMap { it.invokes }
        .filter { m ->
            (m.accessFlags and DexAccessFlags.STATIC) != 0 &&
                m.paramTypeNames == listOf("java.lang.Object") &&
                m.returnTypeName != "void" &&
                m.returnTypeName != "java.lang.Object"
        }
        .distinctBy { it.descriptor }

    // On 1.20.89.0, MutableStateFlow(null) returns sla (implements qla : za4), while Integer.valueOf etc. don't.
    val flowType = upgradeButtonParamsFlowMethod().returnType
    candidates.singleOrNull { m ->
        val retClass = m.returnType ?: return@singleOrNull false
        retClass.descriptor == flowType?.descriptor ||
            retClass.interfaces.any { iface ->
                iface.descriptor == flowType?.descriptor ||
                    iface.interfaces.any { superIface -> superIface.descriptor == flowType?.descriptor }
            }
    } ?: error("TradingView MutableStateFlow factory not found (candidates=${candidates.map { it.descriptor }})")
}

internal val watchlistBannerUpdateMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(WATCHLIST_BANNER_SERVICE)
            name = "updateBanner"
            paramCount(2)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView updateBanner method not found")
}

// 4. Disable Analytics
internal val networkTelemetryInitMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(NETWORK_TELEMETRY)
            name = "initNetworkOtelTelemetry"
            returnType = "void"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView initNetworkOtelTelemetry method not found")
}

internal val snowPlowInitMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            paramTypes(listOf("boolean"))
            addUsingString("tradingview_android", StringMatchType.Equals)
        }
    }.singleOrNull {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            (it.accessFlags and DexAccessFlags.STATIC) == 0
    } ?: error("TradingView SnowPlow init method not found")
}

internal val analyticsServiceCtorMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(ANALYTICS_SERVICE)
            name = "<init>"
            paramCount(2)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView AnalyticsServiceImpl.<init> not found")
}

internal val chartWebViewClientFinishedMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            paramTypes(listOf("android.webkit.WebView", "java.lang.String"))
            addUsingString("webViewClient: onPageFinished, url: ", StringMatchType.Equals)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView ChartWebViewClient.onPageFinished not found")
}

// 5. Skip Chart Tour
internal val chartTutorialOpenMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(CHART_TUTORIAL)
            name = "open"
            returnType = "void"
            paramTypes(listOf("boolean"))
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView ChartTutorialDelegate.open not found")
}

// 6. Skip Sign-Up Screen
internal val onboardingNeedShowMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(ONBOARDING_INTERACTOR)
            name = "needShowOnboarding"
            returnType = "java.lang.Object"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView needShowOnboarding method not found")
}

// 7. Show Ultimate Badge (cosmetic)
internal val currentUserBadgeMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(CURRENT_USER)
            name = "getUserBadgeType"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView CurrentUser.getUserBadgeType not found")
}

// 8. Hide Community Tab
internal val bottomTabInitViewsMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(BOTTOM_TAB_VIEW)
            name = "initViews"
            returnType = "void"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView BottomTabView.initViews not found")
}

// 9. Hide Referral and Rating Rows
internal val menuSectionMainRowsMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(MENU_MAPPER)
            name = "getMainRows"
            returnType = "java.util.List"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView MenuSectionStateMapper.getMainRows not found")
}

// 10. Hide Minds and Ideas Tabs
internal val symbolCreateTabsMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(SOCIAL_DELEGATE)
            name = "createTabs"
            returnType = "java.util.List"
            paramTypes(listOf("boolean"))
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView SocialContentDelegate.createTabs not found")
}

internal val symbolUpdateTabsMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(SOCIAL_DELEGATE)
            name = "updateTabs"
            returnType = "void"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView SocialContentDelegate.updateTabs not found")
}

internal val chipTabLayoutSetTabsDefaultMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(CHIP_TAB_LAYOUT)
            name = "setTabs\$default"
            returnType = "void"
            paramCount(7)
        }
    }.singleOrNull {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            (it.accessFlags and DexAccessFlags.STATIC) != 0
    } ?: error("TradingView ChipTabLayout.setTabs\$default not found")
}

// 11. Hide Watchlist Bar
internal val watchlistPresenterRestrictMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(WATCHLIST_PRESENTER)
            name = "updateUserRestrictingConditions"
            returnType = "void"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView WatchlistPresenter.updateUserRestrictingConditions not found")
}

internal val watchlistChipConvertMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(WATCHLIST_CHIP)
            name = "convert"
            returnType = "java.util.List"
            paramTypes(listOf("java.util.List"))
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView WatchlistChip.convert not found")
}

internal val watchlistSetEditableMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(WATCHLIST_FRAGMENT)
            name = "setChipsEditableMode"
            returnType = "void"
            paramTypes(listOf("boolean"))
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView WatchlistFragment.setChipsEditableMode not found")
}

internal val watchlistCatalogCollectorMethod = findMethodDirect {
    findMethod {
        searchPackages("$WATCHLIST_PKG.view")
        matcher {
            name = "invokeSuspend"
            returnType = "java.lang.Object"
            paramTypes(listOf("java.lang.Object"))
        }
    }.singleOrNull { method ->
        (method.accessFlags and NON_CONCRETE_MASK) == 0 &&
            method.declaredClassName.startsWith("$WATCHLIST_FRAGMENT\$") &&
            method.invokes.any { it.declaredClassName == WATCHLIST_CHIP && it.name == "convert" } &&
            method.invokes.any { it.declaredClassName == CHIPS_VIEW_UTILS && it.name == "updateWatchlistChipAdapter" }
    } ?: error("TradingView WatchlistFragment catalog collector not found")
}

internal val watchlistChipAdapterUpdateMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(CHIPS_VIEW_UTILS)
            name = "updateWatchlistChipAdapter"
            returnType = "void"
            paramCount(2)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView ChipsViewUtils.updateWatchlistChipAdapter not found")
}

// 12. Hide Broker UI
internal val featureToggleBrokerTradingPanelMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(FEATURE_TOGGLES)
            name = "isChartTradingPanelEnabled"
            returnType = "boolean"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView isChartTradingPanelEnabled not found")
}

internal val featureToggleBrokerOAuthMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(FEATURE_TOGGLES)
            name = "isBrokerOAuthEnabled"
            returnType = "boolean"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView isBrokerOAuthEnabled not found")
}

internal val marketBrokersBlockMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(MARKET_BLOCK_BUILDER)
            name = "block"
            returnType = "java.util.List"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView MarketUIBlockBuilderKt.block not found")
}

internal val marketFragmentOnViewCreatedMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(MARKET_FRAGMENT)
            name = "onViewCreated"
            returnType = "void"
            paramTypes(listOf("android.view.View", "android.os.Bundle"))
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView MarketFragment.onViewCreated not found")
}

internal val tradingButtonBindMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(TRADING_BUTTON_VIEW)
            name = "bindTradingState"
            returnType = "void"
            paramCount(1)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView TradingButtonView.bindTradingState not found")
}

internal val symbolScreenTradingButtonMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(SYMBOL_TRADE_BUTTON)
            name = "SymbolScreenTradingButton"
            returnType = "void"
            paramCount(4)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView SymbolScreenTradingButton not found")
}

internal val chartPanelButtonIsVisibleMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(PANEL_BUTTON_ITEM)
            name = "isVisible"
            returnType = "boolean"
            paramCount(0)
        }
    }.singleOrNull { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        ?: error("TradingView ChartNativePanelPresentationButtonItem.isVisible not found")
}
