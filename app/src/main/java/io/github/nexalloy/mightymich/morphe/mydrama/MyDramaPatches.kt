package io.github.nexalloy.mightymich.morphe.mydrama

import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.patch

val UnlockPremium = patch(
    name = "Unlock Premium",
    description = "Forces Adapty access levels, subscriptions, and local app VIP getters active/lifetime (server-side episode locks may remain).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    var primaryCount = 0
    var fallbackCount = 0
    var appVipCount = 0

    runCatching {
        val trueMethods = ::adaptyPrimaryTrueMethods.dexMethodList
        trueMethods.forEach { method ->
            runCatching {
                method.hookMethod(returnTrue)
                primaryCount++
            }
        }
    }

    runCatching {
        val falseMethods = ::adaptyPrimaryFalseMethods.dexMethodList
        falseMethods.forEach { method ->
            runCatching {
                method.hookMethod(returnFalse)
                primaryCount++
            }
        }
    }

    if (primaryCount == 0) {
        runCatching {
            val fallbackMethods = ::adaptyFallbackTrueMethods.dexMethodList
            fallbackMethods.forEach { method ->
                runCatching {
                    method.hookMethod(returnTrue)
                    fallbackCount++
                }
            }
        }
    }

    runCatching {
        val appVipMethods = ::myDramaAppVipTrueMethods.dexMethodList
        appVipMethods.forEach { method ->
            runCatching {
                method.hookMethod(returnTrue)
                appVipCount++
            }
        }
    }

    XposedBridge.log(
        "NexAlloy: My Drama UnlockPremium hooked primary=$primaryCount fallback=$fallbackCount appVip=$appVipCount",
    )
}
