package io.github.nexalloy.mightymich.morphe.mydrama

import io.github.nexalloy.morphe.findMethodListDirect
import org.luckypray.dexkit.DexAccessFlags

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE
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
