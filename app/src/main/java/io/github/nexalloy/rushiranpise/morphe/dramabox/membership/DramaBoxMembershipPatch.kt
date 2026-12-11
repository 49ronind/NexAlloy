package io.github.nexalloy.rushiranpise.morphe.dramabox.membership

import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.patch

val MembershipUnlock = patch(
    name = "Unlock VIP membership",
    description = "Unlocks DramaBox VIP membership, global DataStore VIP state, 1080p HD quality, and episode charge/lock gates (v5.8.1 and v7.x).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val returnZero = XC_MethodReplacement.returnConstant(0)
    val returnOne = XC_MethodReplacement.returnConstant(1)
    val returnTwo = XC_MethodReplacement.returnConstant(2)
    val returnThree = XC_MethodReplacement.returnConstant(3)

    // --- v7.x Service Interfaces & Global DataStore VIP Getter ---
    runCatching {
        ::loginServiceIsVipMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }
    runCatching {
        ::globalVipStateGetterMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(returnTrue) }
        }
    }
    runCatching {
        ::bizServiceCheckVipExpiredMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    // --- v7.x Account, MemberType & Subscription Models ---
    listOf(
        ApiUserInfoIsVipFingerprint,
        LoginResultIsVipFingerprint,
        RecordIsVipTypeFingerprint,
        AlbumDataGetVipFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTrue) }
    }

    listOf(
        DataUserInfoGetIsVipFingerprint,
        BasicUserInfoIsVipFingerprint,
        SubInfoIsVipFingerprint,
        SubInfoListIsVipFingerprint,
        AlbumDataIsVipFingerprint,
        DramaPurchaseIsVipFingerprint,
        DramaPurchaseChangeSubStatusFingerprint,
        DramaPurchaseAllBonusFingerprint,
        DramaPurchaseAllCoinsFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnOne) }
    }

    runCatching {
        DramaPurchaseMembershipStatusFingerprint.hookMethod(returnTwo)
    }

    listOf(
        DataUserInfoMemberTypeFingerprint,
        BasicUserInfoMemberTypeFingerprint,
        BillingParamsInfoMemberTypeFingerprint,
        SubscribeInfoMemberTypeFingerprint,
        RechargePopUpMemberTypeFingerprint,
        DramaPurchaseMemberTypeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnThree) }
    }

    runCatching {
        DataUserInfoSetIsVipFingerprint.hookMethod {
            before { param ->
                param.args[0] = 1
            }
        }
    }

    // --- v7.x Album, Chapter & HD Quality Gates ---
    listOf(
        AlbumDataNeedCuttingTipFingerprint,
        AlbumDataNeedInteractionTipFingerprint,
        AlbumDataNeedTriggerWarnTipFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnFalse) }
    }

    listOf(
        RechargePopUpNeedPopUpFingerprint,
        ChapterGetLockUiFingerprint,
        ChapterNeedInterstitialAdFingerprint,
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
