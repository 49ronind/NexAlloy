package io.github.nexalloy.rushiranpise.morphe.dramabox.membership

import de.robv.android.xposed.XC_MethodReplacement
import io.github.nexalloy.patch

private const val MAX_EXPIRE_TIMESTAMP = 5195982755840L
private const val MAX_POINTS = 9999999
private const val MAX_BALANCE = 999999999

val MembershipUnlock = patch(
    name = "Unlock VIP membership",
    description = "Unlocks DramaBox VIP membership, MembershipCardInfo/CenterBean status, balances, expiry timestamps, 1080p HD quality, and episode charge/lock gates (v5.8.1 and v7.3.0+).",
) {
    val returnTrue = XC_MethodReplacement.returnConstant(true)
    val returnFalse = XC_MethodReplacement.returnConstant(false)
    val returnZero = XC_MethodReplacement.returnConstant(0)
    val returnOne = XC_MethodReplacement.returnConstant(1)
    val returnTwo = XC_MethodReplacement.returnConstant(2)
    val returnThree = XC_MethodReplacement.returnConstant(3)
    val returnEmptyString = XC_MethodReplacement.returnConstant("")
    val returnMaxPoints = XC_MethodReplacement.returnConstant(MAX_POINTS)
    val returnMaxBalance = XC_MethodReplacement.returnConstant(MAX_BALANCE)
    val returnMaxExpire = XC_MethodReplacement.returnConstant(MAX_EXPIRE_TIMESTAMP)

    // --- v7.x Service Interfaces ---
    runCatching {
        ::bizServiceCheckVipExpiredMethods.dexMethodList.forEach { method ->
            runCatching { method.hookMethod(XC_MethodReplacement.DO_NOTHING) }
        }
    }

    // --- v7.x UnlockData & Promo Space (Next-Chapter Unlock + Preview Loop Fix) ---
    listOf(
        UnlockDataStatusFingerprint, // UnlockStatus.Free = 1
        UnlockDataVipQualityTypeFingerprint,
        AlbumDataVipQualityTypeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnOne) }
    }

    runCatching {
        MemberAdSpaceTextWithDiscountFingerprint.hookMethod(returnEmptyString)
    }

    // --- v7.x MembershipCardInfo & MembershipCenterBean ---
    listOf(
        MembershipCardClaimedPointsFingerprint,
        MembershipCardIsMemFingerprint,
        MembershipCenterIsMemFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTrue) }
    }

    listOf(
        MembershipCardStatusFingerprint,
        MembershipCenterStatusFingerprint,
        PointsRewardListStatusFingerprint,
        PointsTaskInfoStatusFingerprint,
        DramaPurchaseMembershipStatusFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnTwo) }
    }

    runCatching {
        MembershipCardPointsFingerprint.hookMethod(returnMaxPoints)
    }

    listOf(
        MembershipCardExpireTimestampFingerprint,
        SubscribeInfoRemainTimeFingerprint,
        SubscribeInfoEndTimeFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnMaxExpire) }
    }

    // --- v7.x Account, MemberType, Balance & Subscription Models ---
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

    listOf(
        BasicUserInfoCoinsFingerprint,
        BasicUserInfoBonusFingerprint,
    ).forEach { fp ->
        runCatching { fp.hookMethod(returnMaxBalance) }
    }

    listOf(
        MembershipCardMemberTypeFingerprint,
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
        UnlockDataPreviewSwitchFingerprint,
        ChapterPreviewSwitchFingerprint,
        MemberAdSpaceHasDiscountFingerprint,
        MemberAdSpaceShowSpaceFingerprint,
        MembershipCardIsUnsubscribeFingerprint,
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
