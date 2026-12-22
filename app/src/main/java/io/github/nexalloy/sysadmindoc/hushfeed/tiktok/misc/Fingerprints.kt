package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.misc

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.methodCall
import org.luckypray.dexkit.query.enums.StringMatchType

object ShareUrlTrackerFingerprint : Fingerprint(
    isStatic = true,
    returnType = "Ljava/lang/String;",
    strings = listOf("utm_campaign", "share_link_id"),
    custom = {
        paramCount(min = 2)
    },
)

object CheckSimChangeTaskFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/legoImpl/task/CheckSIMChangeTask;",
    name = "run",
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
    strings = listOf("last_sim_info", "last_check_time", "ttac_sim_change_detect"),
)

object CommentClipDataBuilderFingerprint : Fingerprint(
    isStatic = true,
    returnType = "Landroid/content/ClipData;",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "Ljava/util/List;"),
    strings = listOf("copy_label"),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/content/ClipData;",
            name = "newPlainText",
        ),
    ),
)

object SparkThirdRouterOpenFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(
        "Landroid/content/Context;",
        "Lcom/bytedance/hybrid/spark/third/router/SparkThirdContext;",
    ),
    strings = listOf("ContainerId", "Context_startActivity_1"),
)

object StoryLinkSheetFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Lcom/ss/android/ugc/aweme/sticker/data/InteractStickerStruct;"),
    strings = listOf("external_website_security_pop_up_window_show"),
)

object NewsLinkOpenFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;", "L"),
    strings = listOf("author_id", "anchor_id"),
)

object ArticleStickerOpenFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;", "Ljava/util/Map;"),
    strings = listOf("article_sticker_h5_page"),
)

object ChatLinkOpenFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;", "Z"),
    strings = listOf("openUrl: ", "need_sec_link"),
)

object SparkActivityOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/hybrid/spark/page/SparkActivity;",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    strings = listOf("SparkContextContainerId"),
)

val regionRequestBuilderMethod = findMethodDirect {
    findMethod {
        matcher {
            usingStrings("auto_time_zone")
        }
    }.single { method ->
        val invokedClasses = method.invokes.map { it.className }.toSet()
        "com.bytedance.i18n.region.network.model.RequestModel" in invokedClasses &&
            "com.bytedance.i18n.region.network.model.SimInfoModel" in invokedClasses
    }
}

val securityOperatorCollectorMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                className("cs.bd.", StringMatchType.StartsWith)
            }
            returnType = "java.lang.Object"
            paramTypes(listOf("long", "java.lang.String", "java.lang.Object"))
            addUsingString("phone", StringMatchType.Equals)
            addUsingString("/", StringMatchType.Equals)
        }
    }.filter { method ->
        method.invokes.any { invoked ->
            if (invoked.returnTypeName != "java.lang.String") {
                false
            } else if (invoked.className == "android.telephony.TelephonyManager") {
                invoked.name == "getNetworkOperator"
            } else {
                invoked.paramTypeNames.firstOrNull() == "android.telephony.TelephonyManager" &&
                    runCatching { invoked.invokes }.getOrDefault(emptyList()).any { inner ->
                        inner.className == "android.telephony.TelephonyManager" &&
                            inner.name == "getNetworkOperator"
                    }
            }
        }
    }
}
