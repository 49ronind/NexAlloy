package io.github.nexalloy.mightymich.morphe.mydrama

import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.getObjectFieldOrNull
import io.github.nexalloy.patch
import io.github.nexalloy.setObjectField
import org.json.JSONObject
import java.lang.reflect.Constructor
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean

private const val PREMIUM_ACCESS_LEVEL_ID = "premium"
private const val ACCESS_LEVEL_CLASS = "com.adapty.models.AdaptyProfile\$AccessLevel"
private const val IMMUTABLE_MAP_CLASS = "com.adapty.utils.ImmutableMap"

private object AdaptyPremiumInjector {
    private val loggedOnce = AtomicBoolean(false)

    @Volatile
    private var cachedAccessLevelCtor: Constructor<*>? = null

    @Volatile
    private var cachedImmutableMapCtor: Constructor<*>? = null

    @Suppress("UNCHECKED_CAST")
    fun inject(existingImmutableMap: Any?, classLoader: ClassLoader): Any? = runCatching {
        val baseMap = existingImmutableMap?.getObjectFieldOrNull("map") as? Map<Any?, Any?>
        val merged = LinkedHashMap<Any?, Any?>()
        if (baseMap != null) merged.putAll(baseMap)
        if (!merged.containsKey(PREMIUM_ACCESS_LEVEL_ID)) {
            val accessLevelCtor = cachedAccessLevelCtor ?: classLoader.loadClass(ACCESS_LEVEL_CLASS)
                .getDeclaredConstructor(
                    String::class.java, // id
                    Boolean::class.javaPrimitiveType, // isActive
                    String::class.java, // vendorProductId
                    String::class.java, // offerId
                    String::class.java, // store
                    String::class.java, // activatedAt
                    String::class.java, // startsAt
                    String::class.java, // renewedAt
                    String::class.java, // expiresAt
                    Boolean::class.javaPrimitiveType, // isLifetime
                    String::class.java, // cancellationReason
                    Boolean::class.javaPrimitiveType, // isRefund
                    String::class.java, // activeIntroductoryOfferType
                    String::class.java, // activePromotionalOfferType
                    String::class.java, // activePromotionalOfferId
                    Boolean::class.javaPrimitiveType, // willRenew
                    Boolean::class.javaPrimitiveType, // isInGracePeriod
                    String::class.java, // unsubscribedAt
                    String::class.java, // billingIssueDetectedAt
                ).also {
                    it.isAccessible = true
                    cachedAccessLevelCtor = it
                }
            val fakeLevel = accessLevelCtor.newInstance(
                PREMIUM_ACCESS_LEVEL_ID,
                true,
                "premium_yearly",
                null,
                "play_store",
                "2025-01-01T00:00:00.000Z",
                "2025-01-01T00:00:00.000Z",
                "2026-01-01T00:00:00.000Z",
                "2099-12-31T23:59:59.000Z",
                true,
                null,
                false,
                null,
                null,
                null,
                true,
                false,
                null,
                null,
            )
            merged[PREMIUM_ACCESS_LEVEL_ID] = fakeLevel
        }
        val mapCtor = cachedImmutableMapCtor ?: classLoader.loadClass(IMMUTABLE_MAP_CLASS)
            .getDeclaredConstructor(Map::class.java).also {
                it.isAccessible = true
                cachedImmutableMapCtor = it
            }
        val updated = mapCtor.newInstance(merged)
        if (loggedOnce.compareAndSet(false, true)) {
            XposedBridge.log(
                "NexAlloy: My Drama injected synthetic '$PREMIUM_ACCESS_LEVEL_ID' AccessLevel " +
                    "(serverKeys=${baseMap?.keys?.joinToString() ?: "null"})",
            )
        }
        updated
    }.onFailure {
        if (loggedOnce.compareAndSet(false, true)) {
            XposedBridge.log("NexAlloy: My Drama AccessLevel injection failed (${it.message})")
        }
    }.getOrNull()
}

private val RC_ENTITLEMENTS = listOf(
    "full_access" to "dashdramas.10d_week_full_access_5d_trial",
    "premium" to "dashdramas.premium.10_week_trial",
    "vip_sub" to "dashdramas.premium.10d_week_vip_intro",
    "early_access" to "dashdramas.early_access_offer.20d",
    "intro_sub" to "dashdramas.premium.10_week_trial_intro",
)
private const val RC_ENTITLEMENT_INFO_CLASS = "com.revenuecat.purchases.EntitlementInfo"
private const val RC_PERIOD_TYPE_CLASS = "com.revenuecat.purchases.PeriodType"
private const val RC_STORE_CLASS = "com.revenuecat.purchases.Store"
private const val RC_OWNERSHIP_TYPE_CLASS = "com.revenuecat.purchases.OwnershipType"
private const val RC_VERIFICATION_CLASS = "com.revenuecat.purchases.VerificationResult"
private const val RC_PURCHASE_EPOCH_MS = 1735689600000L // 2025-01-01T00:00:00Z
private const val RC_EXPIRATION_EPOCH_MS = 4102444799000L // 2099-12-31T23:59:59Z

private object RevenueCatPremiumInjector {
    private val loggedOnce = AtomicBoolean(false)

    @Volatile
    private var cachedEntitlementCtor: Constructor<*>? = null

    @Volatile
    private var cachedEnums: Array<Any>? = null

    private fun loadEnums(classLoader: ClassLoader): Array<Any> {
        cachedEnums?.let { return it }
        val periodNormal = classLoader.loadClass(RC_PERIOD_TYPE_CLASS).getField("NORMAL").get(null)!!
        val storePlay = classLoader.loadClass(RC_STORE_CLASS).getField("PLAY_STORE").get(null)!!
        val ownershipPurchased = classLoader.loadClass(RC_OWNERSHIP_TYPE_CLASS).getField("PURCHASED").get(null)!!
        val verified = classLoader.loadClass(RC_VERIFICATION_CLASS).getField("VERIFIED").get(null)!!
        return arrayOf(periodNormal, storePlay, ownershipPurchased, verified).also { cachedEnums = it }
    }

    private fun buildEntitlementInfo(
        id: String,
        productId: String,
        classLoader: ClassLoader,
    ): Any {
        val enums = loadEnums(classLoader)
        val ctor = cachedEntitlementCtor ?: classLoader.loadClass(RC_ENTITLEMENT_INFO_CLASS)
            .getDeclaredConstructor(
                String::class.java, // identifier
                Boolean::class.javaPrimitiveType, // isActive
                Boolean::class.javaPrimitiveType, // willRenew
                classLoader.loadClass(RC_PERIOD_TYPE_CLASS), // periodType
                Date::class.java, // latestPurchaseDate
                Date::class.java, // originalPurchaseDate
                Date::class.java, // expirationDate
                classLoader.loadClass(RC_STORE_CLASS), // store
                String::class.java, // productIdentifier
                String::class.java, // productPlanIdentifier
                Boolean::class.javaPrimitiveType, // isSandbox
                Date::class.java, // unsubscribeDetectedAt
                Date::class.java, // billingIssueDetectedAt
                classLoader.loadClass(RC_OWNERSHIP_TYPE_CLASS), // ownershipType
                JSONObject::class.java, // jsonObject
                classLoader.loadClass(RC_VERIFICATION_CLASS), // verification
            ).also {
                it.isAccessible = true
                cachedEntitlementCtor = it
            }
        val purchaseDate = Date(RC_PURCHASE_EPOCH_MS)
        val expirationDate = Date(RC_EXPIRATION_EPOCH_MS)
        return ctor.newInstance(
            id,
            true,
            true,
            enums[0],
            purchaseDate,
            purchaseDate,
            expirationDate,
            enums[1],
            productId,
            null,
            false,
            null,
            null,
            enums[2],
            JSONObject(),
            enums[3],
        )
    }

    fun injectEntitlementInfos(entitlementInfos: Any, classLoader: ClassLoader) {
        runCatching {
            val existingAll = entitlementInfos.getObjectFieldOrNull("all") as? Map<*, *>
            val existingActive = entitlementInfos.getObjectFieldOrNull("active") as? Map<*, *>
            val mergedAll = LinkedHashMap<Any?, Any?>()
            val mergedActive = LinkedHashMap<Any?, Any?>()
            if (existingAll != null) mergedAll.putAll(existingAll)
            if (existingActive != null) mergedActive.putAll(existingActive)

            RC_ENTITLEMENTS.forEach { (id, productId) ->
                if (!mergedActive.containsKey(id)) {
                    val info = buildEntitlementInfo(id, productId, classLoader)
                    mergedAll[id] = info
                    mergedActive[id] = info
                }
            }

            val verified = loadEnums(classLoader)[3]
            entitlementInfos.setObjectField("all", mergedAll)
            entitlementInfos.setObjectField("active", mergedActive)
            entitlementInfos.setObjectField("verification", verified)

            if (loggedOnce.compareAndSet(false, true)) {
                XposedBridge.log(
                    "NexAlloy: My Drama injected RevenueCat entitlements " +
                        "(serverAll=${existingAll?.keys?.joinToString() ?: "null"} " +
                        "serverActive=${existingActive?.keys?.joinToString() ?: "null"})",
                )
            }
        }.onFailure {
            if (loggedOnce.compareAndSet(false, true)) {
                XposedBridge.log("NexAlloy: My Drama RevenueCat injection failed (${it.message})")
            }
        }
    }

    fun injectProductDates(customerInfo: Any) {
        runCatching {
            val purchaseDate = Date(RC_PURCHASE_EPOCH_MS)
            val expirationDate = Date(RC_EXPIRATION_EPOCH_MS)
            val oldExp = customerInfo.getObjectFieldOrNull("allExpirationDatesByProduct") as? Map<*, *>
            val oldPur = customerInfo.getObjectFieldOrNull("allPurchaseDatesByProduct") as? Map<*, *>
            val mergedExp = LinkedHashMap<Any?, Any?>()
            val mergedPur = LinkedHashMap<Any?, Any?>()
            if (oldExp != null) mergedExp.putAll(oldExp)
            if (oldPur != null) mergedPur.putAll(oldPur)
            RC_ENTITLEMENTS.forEach { (_, productId) ->
                mergedExp.putIfAbsent(productId, expirationDate)
                mergedPur.putIfAbsent(productId, purchaseDate)
            }
            customerInfo.setObjectField("allExpirationDatesByProduct", mergedExp)
            customerInfo.setObjectField("allPurchaseDatesByProduct", mergedPur)
        }
    }

    fun injectActiveSubscriptions(existing: Any?): Set<String> {
        val merged = LinkedHashSet<String>()
        if (existing is Set<*>) {
            existing.forEach { item -> if (item is String) merged.add(item) }
        }
        RC_ENTITLEMENTS.forEach { (_, productId) -> merged.add(productId) }
        return merged
    }
}

val UnlockPremium = patch(
    name = "Unlock Premium",
    description = "Unlocks RevenueCat and Adapty entitlements (full_access, premium, vip_sub, early_access, intro_sub) plus local app VIP getters.",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)

    var primaryCount = 0
    var fallbackCount = 0
    var appVipCount = 0
    var profileCount = 0
    var rcCount = 0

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

    runCatching {
        val inits = ::adaptyProfileInits.dexMethodList
        inits.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        val profile = param.thisObject ?: return@after
                        val existing = profile.getObjectFieldOrNull("accessLevels")
                        val updated = AdaptyPremiumInjector.inject(existing, classLoader) ?: return@after
                        profile.setObjectField("accessLevels", updated)
                    }
                }
                profileCount++
            }
        }
    }

    runCatching {
        val getters = ::adaptyProfileAccessLevelGetters.dexMethodList
        getters.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        val updated = AdaptyPremiumInjector.inject(param.result, classLoader) ?: return@after
                        param.result = updated
                    }
                }
                profileCount++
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

    runCatching {
        val rcInfos = ::rcEntitlementInfosInits.dexMethodList
        rcInfos.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        val target = param.thisObject ?: return@after
                        RevenueCatPremiumInjector.injectEntitlementInfos(target, classLoader)
                    }
                }
                rcCount++
            }
        }
    }

    runCatching {
        val rcCustomers = ::rcCustomerInfoInits.dexMethodList
        rcCustomers.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        val target = param.thisObject ?: return@after
                        RevenueCatPremiumInjector.injectProductDates(target)
                    }
                }
                rcCount++
            }
        }
    }

    runCatching {
        val rcActiveSubs = ::rcCustomerInfoActiveSubsGetters.dexMethodList
        rcActiveSubs.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        param.result = RevenueCatPremiumInjector.injectActiveSubscriptions(param.result)
                    }
                }
                rcCount++
            }
        }
    }

    XposedBridge.log(
        "NexAlloy: My Drama UnlockPremium hooked rc=$rcCount primary=$primaryCount profile=$profileCount fallback=$fallbackCount appVip=$appVipCount",
    )
}
