package io.github.nexalloy.rushiranpise.morphe.dramabox.membership

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodListDirect
import org.luckypray.dexkit.DexAccessFlags

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

// =============================================================================
// Legacy v5.8.1 Fallback Fingerprints
// =============================================================================

object VipStateGetterFingerprint : Fingerprint(
    definingClass = "LZ6/dramabox;",
    name = "s2",
    returnType = "Z",
)

object VipStateSetterFingerprint : Fingerprint(
    definingClass = "LZ6/dramabox;",
    name = "E7",
    returnType = "V",
    parameters = listOf("Z"),
)

object BillingSuccessFingerprint : Fingerprint(
    definingClass = "Lx9/switch;",
    name = "l1",
    returnType = "V",
    parameters = listOf("Lcom/lib/recharge/bean/DramaPurchase;"),
)

// =============================================================================
// v7.x (7.3.0+) Service Interfaces (R8-Safe)
// =============================================================================
// Note: Do NOT hook ILoginService.isVip() / global DataStore VIP getter (Lyg/a;->e1()Z):
// forcing e1()=true sends "vip":true to the unlock API (LUj/q0) and switches
// mMediaSourceController (LHj/b) & AliPlayerManager (Lnh/S) onto VIP-only branches
// that break adjacent chapter transitions.

val bizServiceCheckVipExpiredMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.common.IBizService")
        }
    }.findMethod {
        matcher {
            name = "checkVipExpiredAndUpdateRetain"
            returnType = "void"
            paramTypes("int")
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
}

// =============================================================================
// v7.x (7.3.0+) MembershipCardInfo & MembershipCenterBean
// =============================================================================

object MembershipCardStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "getMembershipStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MembershipCardMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MembershipCardExpireTimestampFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "getMemberExpireTimeStamp",
    returnType = "Ljava/lang/Long;",
    parameters = emptyList(),
)

object MembershipCardPointsFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "getPoints",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MembershipCardClaimedPointsFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "getClaimedPoints",
    returnType = "Ljava/lang/Boolean;",
    parameters = emptyList(),
)

object MembershipCardIsMemFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "isMem",
    returnType = "Z",
    parameters = emptyList(),
)

object MembershipCardIsUnsubscribeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCardInfo;",
    name = "isUnsubscribe",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MembershipCenterStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCenterBean;",
    name = "getMembershipStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MembershipCenterIsMemFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MembershipCenterBean;",
    name = "isMem",
    returnType = "Z",
    parameters = emptyList(),
)

object PointsRewardListStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/PointsRewardList;",
    name = "getMembershipStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object PointsTaskInfoStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/PointsTaskInfo;",
    name = "getMembershipStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MemberAdSpaceHasDiscountFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MemberAdvertisingSpace;",
    name = "getHasDiscount",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MemberAdSpaceShowSpaceFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MemberAdvertisingSpace;",
    name = "getShowSpace",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object MemberAdSpaceTextWithDiscountFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/membership/MemberAdvertisingSpace;",
    name = "getSpaceTextWithDiscount",
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
)

// =============================================================================
// v7.x (7.2.0 / 7.3.0+) UnlockData (Required for Next-Chapter Transitions)
// =============================================================================

object UnlockDataStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UnlockData;",
    name = "getStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object UnlockDataPreviewSwitchFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UnlockData;",
    name = "getPreviewSwitch",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object UnlockDataVipQualityTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UnlockData;",
    name = "getVipQualityType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

// =============================================================================
// v7.x (7.3.0+) Account, MemberType, Balance & Subscription Models
// =============================================================================

object ApiUserInfoIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/storymatrix/drama/api/login/UserInfo;",
    name = "isVip",
    returnType = "Z",
    parameters = emptyList(),
)

object LoginResultIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/storymatrix/drama/api/login/LoginResult;",
    name = "isVip",
    returnType = "Z",
    parameters = emptyList(),
)

object DataUserInfoGetIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UserInfo;",
    name = "getIsVip",
    returnType = "I",
    parameters = emptyList(),
)

object DataUserInfoSetIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UserInfo;",
    name = "setIsVip",
    returnType = "V",
    parameters = listOf("I"),
)

object DataUserInfoMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/UserInfo;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object BasicUserInfoIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BasicUserInfo;",
    name = "isVip",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object BasicUserInfoMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BasicUserInfo;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object BasicUserInfoCoinsFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BasicUserInfo;",
    name = "getCoins",
    returnType = "I",
    parameters = emptyList(),
)

object BasicUserInfoBonusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BasicUserInfo;",
    name = "getBonus",
    returnType = "I",
    parameters = emptyList(),
)

object BillingParamsInfoMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BillingParamsInfo;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object SubscribeInfoMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SubscribeInfo;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object SubscribeInfoRemainTimeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SubscribeInfo;",
    name = "getRemainTime",
    returnType = "J",
    parameters = emptyList(),
)

object SubscribeInfoEndTimeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SubscribeInfo;",
    name = "getSubscribeEndTime",
    returnType = "J",
    parameters = emptyList(),
)

object RechargePopUpMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/RechargePopUp;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object RechargePopUpNeedPopUpFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/RechargePopUp;",
    name = "getNeedPopUp",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object SubInfoIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SubInfo;",
    name = "isVip",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object SubInfoListIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SubInfoList;",
    name = "isVip",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object RecordIsVipTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Record;",
    name = "isVipType",
    returnType = "Z",
    parameters = emptyList(),
)

object DramaPurchaseIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "isVip",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object DramaPurchaseMemberTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "getMemberType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object DramaPurchaseMembershipStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "getMembershipStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object DramaPurchaseChangeSubStatusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "getChangeSubscriptionStatus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object DramaPurchaseAllBonusFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "getAllBonus",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object DramaPurchaseAllCoinsFingerprint : Fingerprint(
    definingClass = "Lcom/lib/recharge/bean/DramaPurchase;",
    name = "getAllCoins",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

// =============================================================================
// v7.x (7.3.0+) Album, Chapter & HD Quality Gates
// =============================================================================

object AlbumDataGetVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "getVip",
    returnType = "Ljava/lang/Boolean;",
    parameters = emptyList(),
)

object AlbumDataIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "isVip",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object AlbumDataVipQualityTypeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "getVipQualityType",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object AlbumDataNeedCuttingTipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "getNeedCuttingTip",
    returnType = "Ljava/lang/Boolean;",
    parameters = emptyList(),
)

object AlbumDataNeedInteractionTipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "getNeedInteractionTip",
    returnType = "Ljava/lang/Boolean;",
    parameters = emptyList(),
)

object AlbumDataNeedTriggerWarnTipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/AlbumData;",
    name = "getNeedTriggerWarnTip",
    returnType = "Ljava/lang/Boolean;",
    parameters = emptyList(),
)

object ChapterGetLockUiFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "getLockUi",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object ChapterNeedInterstitialAdFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "getNeedInterstitialAd",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object ChapterIsChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "isCharge",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object ChapterIsPayFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "isPay",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object ChapterPreviewSwitchFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "getPreviewSwitch",
    returnType = "I",
    parameters = emptyList(),
)

object ChapterVoIsChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/ChapterVo;",
    name = "isCharge",
    returnType = "I",
    parameters = emptyList(),
)

object ChapterBeanIsChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/ChapterBean;",
    name = "isCharge",
    returnType = "I",
    parameters = emptyList(),
)

object QualityBeanIsVipEquityFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/QualityBean;",
    name = "isVipEquity",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object VideoPathIsVipEquityFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/actor/VideoPath;",
    name = "isVipEquity",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)
