package io.github.nexalloy.revanced.zalo.ads

import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.revanced.zalo.ZaloFeedKeys
import org.luckypray.dexkit.query.enums.StringMatchType

object FeedAdsBindFingerprint : Fingerprint(
    strings = listOf("zinstantMediaType"),
    returnType = "V",
)

object FeedAdsLayoutHeightFingerprint : Fingerprint(
    classFingerprint = FeedAdsBindFingerprint,
    name = "getZInstantLayoutHeight",
    returnType = "I",
)

val feedItemPreCheckFingerprint = findMethodDirect {
    findMethod {
        matcher {
            usingStrings(listOf(ZaloFeedKeys.PRE_CHECK), StringMatchType.Equals)
            returnType = "boolean"
            paramTypes(listOf("org.json.JSONObject"))
        }
    }.filter { candidate ->
        candidate.invokes.any { it.className == "org.json.JSONArray" && it.name == "get" }
    }.single()
}

object StoryAdsBindFingerprint : Fingerprint(
    strings = listOf("click_story_ad_cta", "click_name_story_ad", "send_message_story_ad"),
    returnType = "V",
)

object OutstreamAdsLayoutFingerprint : Fingerprint(
    strings = listOf("outstream_ads_close", "outstream_ads_skip", "skip_ads_second"),
    returnType = "V",
)

object AdsTemplateLayoutFingerprint : Fingerprint(
    strings = listOf("cta_ad_show"),
    returnType = "V",
)

object AdsNativeLayoutFingerprint : Fingerprint(
    name = "getStartTimeShow",
    returnType = "J",
    parameters = emptyList(),
    custom = {
        declaredClass { className(".AdsNativeLayout", StringMatchType.EndsWith) }
    },
)

val advertisingItemFingerprints = findMethodListDirect {
    findMethod {
        matcher {
            name = "getAdvertisingContent"
            returnType = "com.zing.zalo.shortvideo.domain.entity.content.Content"
            paramCount = 0
        }
    }
}
