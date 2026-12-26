package io.github.nexalloy.epxec.morphe.freereels.premium

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.opcodeEnum
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.query.enums.StringMatchType

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE
private const val WALLET_BEAN_CLASS = "com.dramawave.shared.models.bean.WalletBean"
private const val AD_CORE_PACKAGE = "com.dramawave.shared.ad.core"

/**
 * Resolves WalletBean.isVip() (e.g. M()Z in 2.4.x-2.5.x, T()Z in 2.6.10) by structure
 * instead of its obfuscated name: `return this.vipLevel > 0` (IGET + IF_LEZ).
 * If multiple ()Z methods ever share that shape, pick the one called most often in WalletBean.
 */
val freereelsVipMethod = findMethodDirect {
    val boolGetters = findMethod {
        matcher {
            declaredClass(WALLET_BEAN_CLASS)
            returnType = "boolean"
            paramCount(0)
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            (it.accessFlags and DexAccessFlags.STATIC) == 0
    }

    val candidates = boolGetters.filter { method ->
        val ops = method.instructions.map { it.opcodeEnum }
        ops.size == 6 &&
            ops[0] == Opcode.IGET &&
            ops[1] == Opcode.IF_LEZ &&
            ops[2] == Opcode.CONST_4 &&
            ops[3] == Opcode.RETURN &&
            ops[4] == Opcode.CONST_4 &&
            ops[5] == Opcode.RETURN
    }

    when {
        candidates.size == 1 -> candidates.single()
        candidates.size > 1 -> {
            val callerCounts = candidates.associateWith { candidate ->
                boolGetters.count { caller ->
                    caller.descriptor != candidate.descriptor &&
                        caller.invokes.any { it.descriptor == candidate.descriptor }
                }
            }
            val top = callerCounts.entries.maxBy { it.value }
            require(top.value > 0 && callerCounts.values.count { it == top.value } == 1) {
                "Ambiguous FreeReels WalletBean VIP getter candidates: " +
                    callerCounts.entries.joinToString { "${it.key.descriptor}(${it.value})" }
            }
            top.key
        }
        else -> error("FreeReels WalletBean VIP getter not found")
    }
}

object FreereelsDownloadAdsFingerprint : Fingerprint(
    definingClass = "Lcom/dramawave/feature/home/download/viewmodel/VideoDownloadViewModel;",
    name = "<init>",
    returnType = "V",
    parameters = listOf(
        "Lcom/dramawave/service/api/repository/HomeRepository;",
        "Lcom/dramawave/feature/home/download/reward/DownloadResolutionRewardScheduler;",
        "Landroidx/lifecycle/SavedStateHandle;",
    ),
)

/**
 * Resolves the DNS adblock check (e.g. ad.core.E->a() in 2.4.x, ad.core.l0->b() in 2.6.10)
 * by its signature and loopback sinkhole strings ("0.0.0.0" + "::").
 */
val freereelsDnsBlockMethod = findMethodDirect {
    findMethod {
        searchPackages(AD_CORE_PACKAGE)
        matcher {
            returnType = "boolean"
            paramTypes(listOf("java.lang.String", "java.lang.String", "boolean", "boolean"))
            addUsingString("0.0.0.0", StringMatchType.Equals)
            addUsingString("::", StringMatchType.Equals)
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            (it.accessFlags and DexAccessFlags.STATIC) != 0
    }.singleOrNull() ?: error("FreeReels DNS block method not found")
}
