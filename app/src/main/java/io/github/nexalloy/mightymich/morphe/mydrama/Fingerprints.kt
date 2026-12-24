package io.github.nexalloy.mightymich.morphe.mydrama

import io.github.nexalloy.morphe.findMethodListDirect
import org.luckypray.dexkit.DexAccessFlags

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

private val ADAPTY_CLASSES = listOf(
    "com.adapty.models.AdaptyProfile\$AccessLevel",
    "com.adapty.models.AdaptyProfile\$Subscription",
)

private val ADAPTY_TRUE_NAMES = setOf(
    "isActive",
    "isLifetime",
    "isInGracePeriod",
    "getWillRenew",
)

private val ADAPTY_FALLBACK_MARKERS = listOf(
    "isActive in AccessLevel should not be null",
    "AdaptyProfile",
    "accessLevelId",
)

private val ADAPTY_FALLBACK_NAMES = setOf(
    "isActive",
    "isLifetime",
    "getWillRenew",
)

private val APP_VIP_MARKERS = listOf(
    "isSubscribed",
    "isPremium",
    "isVip",
)

private val APP_VIP_NAMES = setOf(
    "isSubscribed",
    "isPremium",
    "isVip",
    "getIsVip",
)

val adaptyPrimaryTrueMethods = findMethodListDirect {
    ADAPTY_CLASSES.flatMap { cls ->
        findMethod {
            matcher {
                declaredClass(cls)
                returnType = "boolean"
                paramCount = 0
            }
        }.filter {
            (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
                it.name in ADAPTY_TRUE_NAMES
        }
    }.distinctBy { it.descriptor }
}

val adaptyPrimaryFalseMethods = findMethodListDirect {
    ADAPTY_CLASSES.flatMap { cls ->
        findMethod {
            matcher {
                declaredClass(cls)
                name = "isRefund"
                returnType = "boolean"
                paramCount = 0
            }
        }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    }.distinctBy { it.descriptor }
}

val adaptyFallbackTrueMethods = findMethodListDirect {
    ADAPTY_FALLBACK_MARKERS.flatMap { marker ->
        findClass {
            matcher {
                usingStrings(marker)
            }
        }.filter { cls ->
            val n = cls.name
            n.contains("adapty", ignoreCase = true) ||
                n.contains("AccessLevel") ||
                n.contains("Subscription")
        }.flatMap { cls ->
            cls.methods.filter {
                (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
                    it.returnTypeName == "boolean" &&
                    it.paramCount == 0 &&
                    it.name in ADAPTY_FALLBACK_NAMES
            }
        }
    }.distinctBy { it.descriptor }
}

val myDramaAppVipTrueMethods = findMethodListDirect {
    APP_VIP_MARKERS.flatMap { marker ->
        findClass {
            matcher {
                usingStrings(marker)
            }
        }.filter { cls ->
            val n = cls.name.lowercase()
            n.startsWith("com.dashdramas") ||
                n.contains("dashdramas") ||
                n.contains("mydrama")
        }.flatMap { cls ->
            cls.methods.filter {
                (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
                    it.returnTypeName == "boolean" &&
                    it.paramCount == 0 &&
                    it.name in APP_VIP_NAMES
            }
        }
    }.distinctBy { it.descriptor }
}

private const val ADAPTY_PROFILE_CLASS = "com.adapty.models.AdaptyProfile"

val adaptyProfileInits = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(ADAPTY_PROFILE_CLASS)
            name = "<init>"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}

val adaptyProfileAccessLevelGetters = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(ADAPTY_PROFILE_CLASS)
            name = "getAccessLevels"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}

private const val RC_ENTITLEMENT_INFOS_CLASS = "com.revenuecat.purchases.EntitlementInfos"
private const val RC_CUSTOMER_INFO_CLASS = "com.revenuecat.purchases.CustomerInfo"

val rcEntitlementInfosInits = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(RC_ENTITLEMENT_INFOS_CLASS)
            name = "<init>"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}

val rcCustomerInfoInits = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(RC_CUSTOMER_INFO_CLASS)
            name = "<init>"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}

val rcCustomerInfoActiveSubsGetters = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(RC_CUSTOMER_INFO_CLASS)
            name = "getActiveSubscriptions"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}
