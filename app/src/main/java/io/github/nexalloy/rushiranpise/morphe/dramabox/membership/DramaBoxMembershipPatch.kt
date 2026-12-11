package io.github.nexalloy.rushiranpise.morphe.dramabox.membership

import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.patch

val MembershipUnlock = patch(
    name = "Unlock VIP membership",
    description = "Unlocks DramaBox VIP membership, HD quality flags, and local chapter/section lock gates (v5.8.1 and v7.x).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val returnOne = XC_MethodReplacement.returnConstant(1)
    val returnZero = XC_MethodReplacement.returnConstant(0)

    // --- v7.x Service Interfaces ---
    runCatching {
        ::loginServiceIsVipMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }
    runCatching {
        ::bizServiceCheckVipExpiredMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    // --- v7.x Account & Subscription Models ---
    listOf(
        ApiUserInfoIsVipFingerprint,
        LoginResultIsVipFingerprint,
        RecordIsVipTypeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTrue) }
    }

    listOf(
        DataUserInfoGetIsVipFingerprint,
        BasicUserInfoIsVipFingerprint,
        SubInfoIsVipFingerprint,
        SubInfoListIsVipFingerprint,
        SectionIsFreeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnOne) }
    }

    runCatching {
        DataUserInfoSetIsVipFingerprint.hookMethod {
            before { param ->
                param.args[0] = 1
            }
        }
    }

    // --- v7.x Chapter, Section & Quality Gates ---
    listOf(
        SectionNeedPayFingerprint,
        ChapterGetChargeFingerprint,
        ChapterInfoGetChargeFingerprint,
        ChapterVoGetChargeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }

    listOf(
        ChapterIsChargeFingerprint,
        ChapterIsPayFingerprint,
        ChapterVoIsChargeFingerprint,
        ChapterBeanIsChargeFingerprint,
        QualityBeanIsVipEquityFingerprint,
        VideoPathIsVipEquityFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnZero) }
    }

    // --- Legacy v5.8.1 Fallback ---
    runCatching {
        VipStateSetterFingerprint.hookMethod {
            before { param ->
                param.args[0] = true
            }
        }
    }
    runCatching {
        VipStateGetterFingerprint.hookMethod(returnTrue)
    }
    runCatching {
        BillingSuccessFingerprint.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }
}
