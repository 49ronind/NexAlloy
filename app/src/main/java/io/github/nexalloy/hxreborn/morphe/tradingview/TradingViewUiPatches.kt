package io.github.nexalloy.hxreborn.morphe.tradingview

import android.view.View
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.callMethod
import io.github.nexalloy.hookMethod
import io.github.nexalloy.patch
import io.github.nexalloy.scopedHook
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

private const val SYMBOL_SHOWN_TAB_COUNT = 2

private object WatchlistBarState {
    val paidPlan = AtomicBoolean(true)
    val singleList = AtomicBoolean(false)
    val editing = AtomicBoolean(false)
}

val HideCommunityTab = patch(
    name = "Hide Community tab",
    description = "Hides the Community tab from the bottom navigation bar.",
    use = false,
) {
    runCatching {
        val target = ::bottomTabInitViewsMethod.dexMethod
        val bottomTabsClass = classLoader.loadClass(BOTTOM_TABS_CLASS)
        val communityEnum = bottomTabsClass.getField("COMMUNITY").get(null)
            ?: error("BottomTabs.COMMUNITY was null")
        val communityIndex = communityEnum.callMethod("getIndex") as Int
        val tabViewClass = classLoader.loadClass(target.className)
        val getTabView = tabViewClass.getDeclaredMethod("getTabView", Int::class.javaPrimitiveType)
            .apply { isAccessible = true }

        ::bottomTabInitViewsMethod.hookMethod {
            after { param ->
                val tab = getTabView.invoke(param.thisObject, communityIndex) as? View ?: return@after
                tab.visibility = View.GONE
            }
        }
        XposedBridge.log("NexAlloy: TradingView HideCommunityTab hooked ${target.className}->${target.name}() (idx=$communityIndex)")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideCommunityTab failed (${it.message})")
    }
}

val HideMenuRows = patch(
    name = "Hide referral and rating rows",
    description = "Hides Refer a friend and Rate us rows from the Menu tab.",
    use = false,
) {
    runCatching {
        val target = ::menuSectionMainRowsMethod.dexMethod
        val referFriendClass = classLoader.loadClass(REFER_FRIEND_CLASS)
        val rateUsClass = classLoader.loadClass(RATE_US_CLASS)
        var itemField: Field? = null

        ::menuSectionMainRowsMethod.hookMethod {
            after { param ->
                val rows = param.result as? List<*> ?: return@after
                if (rows.isEmpty()) return@after
                val filtered = rows.filter { row ->
                    if (row == null) return@filter true
                    val field = itemField ?: row.javaClass.getDeclaredField("item")
                        .apply { isAccessible = true }
                        .also { itemField = it }
                    val item = field.get(row) ?: return@filter true
                    !referFriendClass.isInstance(item) && !rateUsClass.isInstance(item)
                }
                if (filtered.size != rows.size) {
                    param.result = filtered
                }
            }
        }
        XposedBridge.log("NexAlloy: TradingView HideMenuRows hooked ${target.className}->${target.name}()")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideMenuRows failed (${it.message})")
    }
}

val HideMindsIdeasTabs = patch(
    name = "Hide Minds and Ideas tabs",
    description = "Hides the Minds and Ideas tabs on symbol pages, keeping Overview and News.",
    use = false,
) {
    runCatching {
        val createTarget = ::symbolCreateTabsMethod.dexMethod
        ::symbolCreateTabsMethod.hookMethod {
            after { param ->
                val tabs = param.result as? List<*> ?: return@after
                if (tabs.size > SYMBOL_SHOWN_TAB_COUNT) {
                    param.result = ArrayList(tabs.subList(0, SYMBOL_SHOWN_TAB_COUNT))
                }
            }
        }

        val updateMember = ::symbolUpdateTabsMethod.member
        val setTabsDefaultMember = ::chipTabLayoutSetTabsDefaultMethod.member
        updateMember.hookMethod(
            scopedHook(setTabsDefaultMember) {
                before { param ->
                    val tabs = param.args.getOrNull(1) as? List<*> ?: return@before
                    if (tabs.size > SYMBOL_SHOWN_TAB_COUNT) {
                        param.args[1] = ArrayList(tabs.subList(0, SYMBOL_SHOWN_TAB_COUNT))
                    }
                }
            },
        )
        XposedBridge.log("NexAlloy: TradingView HideMindsIdeasTabs hooked ${createTarget.className} (createTabs + updateTabs)")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideMindsIdeasTabs failed (${it.message})")
    }
}

val HideWatchlistBar = patch(
    name = "Hide watchlist bar",
    description = "Hides Add list on free/signed-out accounts and collapses the watchlist bar when only one watchlist exists.",
    use = false,
) {
    runCatching {
        val presenterClass = classLoader.loadClass(::watchlistPresenterRestrictMethod.dexMethod.className)
        val isProUserField = presenterClass.getDeclaredField("isProUser").apply { isAccessible = true }
        ::watchlistPresenterRestrictMethod.hookMethod {
            after { param ->
                WatchlistBarState.paidPlan.set(
                    runCatching { isProUserField.getBoolean(param.thisObject) }.getOrDefault(true),
                )
            }
        }

        val addListChipClass = classLoader.loadClass(ADD_LIST_CHIP_CLASS)
        ::watchlistChipConvertMethod.hookMethod {
            after { param ->
                if (WatchlistBarState.paidPlan.get()) return@after
                val chips = param.result as? List<*> ?: return@after
                val filtered = chips.filter { it == null || !addListChipClass.isInstance(it) }
                if (filtered.size != chips.size) {
                    param.result = ArrayList(filtered)
                }
            }
        }

        val fragmentClass = classLoader.loadClass(::watchlistSetEditableMethod.dexMethod.className)
        val setEditableMethod: Method = fragmentClass.getDeclaredMethod(
            "setChipsEditableMode",
            Boolean::class.javaPrimitiveType,
        ).apply { isAccessible = true }
        ::watchlistSetEditableMethod.hookMethod {
            before { param ->
                val isEditing = param.args[0] as? Boolean ?: return@before
                WatchlistBarState.editing.set(isEditing)
                param.args[0] = isEditing || (!WatchlistBarState.paidPlan.get() && WatchlistBarState.singleList.get())
            }
        }

        val collectorMember = ::watchlistCatalogCollectorMethod.member
        val updateAdapterMember = ::watchlistChipAdapterUpdateMethod.member
        val this0Field = classLoader.loadClass(::watchlistCatalogCollectorMethod.dexMethod.className)
            .getDeclaredField("this\$0")
            .apply { isAccessible = true }
        collectorMember.hookMethod(
            scopedHook(updateAdapterMember) {
                before { param ->
                    val chips = param.args.getOrNull(0) as? List<*> ?: return@before
                    WatchlistBarState.singleList.set(chips.size == 1)
                    val collector = outerParam.thisObject ?: return@before
                    val fragment = runCatching { this0Field.get(collector) }.getOrNull() ?: return@before
                    runCatching { setEditableMethod.invoke(fragment, WatchlistBarState.editing.get()) }
                }
            },
        )
        XposedBridge.log("NexAlloy: TradingView HideWatchlistBar hooked (4 sites)")
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideWatchlistBar failed (${it.message})")
    }
}

val HideBrokerUi = patch(
    name = "Hide broker UI",
    description = "Hides Trade actions, broker entry points, and connect prompts across Explore, symbol pages, and charts.",
    use = false,
) {
    var hooked = 0

    runCatching {
        ::featureToggleBrokerTradingPanelMethod.hookMethod {
            before { param -> param.result = false }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped isChartTradingPanelEnabled (${it.message})")
    }

    runCatching {
        ::featureToggleBrokerOAuthMethod.hookMethod {
            before { param -> param.result = false }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped isBrokerOAuthEnabled (${it.message})")
    }

    runCatching {
        ::marketBrokersBlockMethod.hookMethod {
            before { param -> param.result = emptyList<Any>() }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped MarketBrokersBlock (${it.message})")
    }

    runCatching {
        val marketClass = classLoader.loadClass(::marketFragmentOnViewCreatedMethod.dexMethod.className)
        val brokersBtnField = marketClass.getDeclaredField("brokersBtn").apply { isAccessible = true }
        ::marketFragmentOnViewCreatedMethod.hookMethod {
            after { param ->
                val ref = runCatching { brokersBtnField.get(param.thisObject) }.getOrNull() ?: return@after
                val view = runCatching { ref.callMethod("getNullableView") }.getOrNull() as? View ?: return@after
                view.visibility = View.GONE
            }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped MarketFragment.brokersBtn (${it.message})")
    }

    runCatching {
        ::tradingButtonBindMethod.hookMethod {
            after { param ->
                (param.thisObject as? View)?.visibility = View.GONE
            }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped TradingButtonView (${it.message})")
    }

    runCatching {
        ::symbolScreenTradingButtonMethod.hookMethod {
            before { param -> param.result = null }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped SymbolScreenTradingButton (${it.message})")
    }

    runCatching {
        val buttonClass = classLoader.loadClass(::chartPanelButtonIsVisibleMethod.dexMethod.className)
        val typeField = buttonClass.getDeclaredField("type").apply { isAccessible = true }
        ::chartPanelButtonIsVisibleMethod.hookMethod {
            before { param ->
                val typeName = typeField.get(param.thisObject)?.javaClass?.simpleName ?: return@before
                if (typeName == "Trading" || typeName == "OrderPanel") {
                    param.result = false
                }
            }
        }
        hooked++
    }.onFailure {
        XposedBridge.log("NexAlloy: TradingView HideBrokerUi skipped ChartPanelButton (${it.message})")
    }

    XposedBridge.log("NexAlloy: TradingView HideBrokerUi hooked $hooked/7 sites")
}
