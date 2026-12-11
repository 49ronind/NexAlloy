package io.github.nexalloy.rushiranpise.morphe.dramabox.membership

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodListDirect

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
// v7.x (7.3.0+) Service Interfaces (R8-Rename-Safe)
// =============================================================================

val loginServiceIsVipMethods = findMethodListDirect {
    findClass {
        matcher {
            addInterface("com.storymatrix.drama.api.login.ILoginService")
        }
    }.findMethod {
        matcher {
            name = "isVip"
            returnType = "boolean"
            paramCount = 0
        }
    }
}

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
    }
}

// =============================================================================
// v7.x (7.3.0+) Account & Subscription Models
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

object BasicUserInfoIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/BasicUserInfo;",
    name = "isVip",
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

// =============================================================================
// v7.x (7.3.0+) Chapter, Section & Quality Gates
// =============================================================================

object SectionNeedPayFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/SectionKt;",
    name = "needPay",
    returnType = "Z",
    parameters = listOf("Lcom/lib/data/Select;"),
)

object SectionIsFreeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Section;",
    name = "isFree",
    returnType = "Ljava/lang/Integer;",
    parameters = emptyList(),
)

object ChapterGetChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/Chapter;",
    name = "getChargeChapter",
    returnType = "Ljava/lang/Boolean;",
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

object ChapterInfoGetChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/ChapterInfo;",
    name = "getChargeChapter",
    returnType = "Z",
    parameters = emptyList(),
)

object ChapterVoGetChargeFingerprint : Fingerprint(
    definingClass = "Lcom/lib/data/ChapterVo;",
    name = "getChargeChapter",
    returnType = "Z",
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
