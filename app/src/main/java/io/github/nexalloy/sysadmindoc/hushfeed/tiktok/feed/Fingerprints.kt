package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.feed

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.checkCast
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.methodCall
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.query.enums.StringMatchType

private const val AWEME_DESC = "Lcom/ss/android/ugc/aweme/feed/model/Aweme;"
private const val FEED_ITEM_LIST_DESC = "Lcom/ss/android/ugc/aweme/feed/model/FeedItemList;"
private const val SPLASH_AD_SERVICE_DESC =
    "Lcom/bytedance/ies/ugc/aweme/commercialize/splash/service/ISplashAdService;"
private const val USER_DESC = "Lcom/ss/android/ugc/aweme/profile/model/User;"
private const val VIDEO_ITEM_PARAMS_DESC = "Lcom/ss/android/ugc/aweme/feed/model/VideoItemParams;"
private const val PROFILE_AWEME_LIST_FRAGMENT =
    "Lcom/ss/android/ugc/profile/business/profile/tab/AwemeListFragmentImpl;"
private const val TAKO_RIGHT_BOTTOM_ENTRANCE =
    "Lcom/ss/android/ugc/aweme/tako/otherpage/feed/mainentrance/ui/"

object MainFeedResponseFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/FeedApiService;",
    name = "fetchFeedList",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = FEED_ITEM_LIST_DESC,
    custom = {
        paramCount(1)
    },
)

object FeedApiFetchFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/api/FeedApi;",
    returnType = FEED_ITEM_LIST_DESC,
    filters = listOf(
        fieldAccess(
            definingClass = FEED_ITEM_LIST_DESC,
            name = "preloadAds",
            type = "Ljava/util/List;",
            opcode = Opcode.IGET_OBJECT,
        ),
        methodCall(
            definingClass = SPLASH_AD_SERVICE_DESC,
            parameters = listOf("Ljava/util/List;"),
        ),
    ),
    custom = {
        paramCount(1)
    },
)

val splashAdPreloadMethods = findMethodListDirect {
    val preloadNames = FeedApiFetchFingerprint().invokes
        .filter {
            it.className == "com.bytedance.ies.ugc.aweme.commercialize.splash.service.ISplashAdService" &&
                it.paramTypeNames == listOf("java.util.List")
        }
        .map { it.name }
        .toSet()

    if (preloadNames.isEmpty()) {
        emptyList()
    } else {
        findClass {
            matcher {
                addInterface("com.bytedance.ies.ugc.aweme.commercialize.splash.service.ISplashAdService")
            }
        }.findMethod {
            matcher {
                paramTypes("java.util.List")
            }
        }.filter {
            (it.accessFlags and (DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE)) == 0 &&
                it.name in preloadNames
        }.distinctBy { it.descriptor }
    }
}

object FeedItemListGetItemsFingerprint : Fingerprint(
    definingClass = FEED_ITEM_LIST_DESC,
    name = "getItems",
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object ProfileApiExecuteFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/services/ProfileDependentComponentImpl;",
    name = "apiExecuteGetJSONObject",
    returnType = "Ljava/lang/Object;",
    custom = {
        paramCount(7)
    },
)

object FollowFeedListGetItemsFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/follow/presenter/FollowFeedList;",
    name = "getItems",
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object FriendsFeedAwemeListFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/friendstab/api/FriendsFeedResponse;",
    name = "getAwemeList",
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object RepostFeedDataFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/repostfeed/model/RepostFeedResponse;",
    name = "getRepostFeedData",
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object ProfileRefreshResultFingerprint : Fingerprint(
    definingClass = PROFILE_AWEME_LIST_FRAGMENT,
    returnType = "V",
    parameters = listOf("Ljava/util/List;", "Z"),
    strings = listOf("onRefreshResult: type="),
)

object ProfileLoadMoreResultFingerprint : Fingerprint(
    definingClass = PROFILE_AWEME_LIST_FRAGMENT,
    returnType = "V",
    parameters = listOf("Ljava/util/List;", "Z"),
    strings = listOf("onLoadMoreResult: type="),
)

object ProfileLoadLatestResultFingerprint : Fingerprint(
    definingClass = PROFILE_AWEME_LIST_FRAGMENT,
    returnType = "V",
    parameters = listOf("Ljava/util/List;", "Z"),
    strings = listOf("onLoadLatestResult: type="),
)

object MidAdReplaceFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/feed/platform/panel/midad/MidAdComponent;",
    isStatic = true,
    returnType = "V",
    strings = listOf("midroll_ads_show"),
    custom = {
        paramCount(5)
    },
)

object ProfileAdEligibilityFingerprint : Fingerprint(
    isStatic = true,
    returnType = "Z",
    parameters = listOf(USER_DESC),
    strings = listOf("profile_ad_experiment"),
)

object SearchResultRequestIdFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/search/pages/result/topsearch/core/model/SearchMixFeedList;",
    name = "setRequestId",
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
)

// HushFeed #745: Top results rebuilds streamed chunks after setRequestId; re-filter at the four
// SearchJediMixFeedFragment delivery entries that forward SearchMixFeedList to the ISearchAdMainService pass.
private const val SEARCH_TOP_FRAGMENT_CLASS =
    "com.ss.android.ugc.aweme.search.pages.result.topsearch.core.ui.jedi.SearchJediMixFeedFragment"
private const val SEARCH_MIX_FEED_LIST_CLASS =
    "com.ss.android.ugc.aweme.search.pages.result.topsearch.core.model.SearchMixFeedList"

val searchTopDeliveryMethods = findMethodListDirect {
    val fragmentMethods = findMethod {
        matcher {
            declaredClass(SEARCH_TOP_FRAGMENT_CLASS)
        }
    }
    val adPass = fragmentMethods.singleOrNull { method ->
        val insns = method.instructions
        insns.any { it.fieldRef?.name == "awemeCards" } &&
            insns.any {
                it.classRef?.descriptor?.endsWith("/ISearchAdMainService;") == true ||
                    it.methodRef?.className?.endsWith("ISearchAdMainService") == true ||
                    it.fieldRef?.typeName?.endsWith("ISearchAdMainService") == true
            }
    } ?: return@findMethodListDirect emptyList()

    fragmentMethods.filter { method ->
        (method.accessFlags and DexAccessFlags.STATIC) == 0 &&
            method.returnTypeName == "void" &&
            method.paramTypeNames == listOf(SEARCH_MIX_FEED_LIST_CLASS) &&
            method.invokes.any { it.descriptor == adPass.descriptor }
    }
}

object TouchPointPendantParserFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/util/HashMap;", "Ljava/util/List;", "Z"),
    filters = listOf(
        checkCast("Lcom/bytedance/touchpoint/api/model/NormalPendant;"),
    ),
)

object ProfileRewardsIconBinderFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    filters = listOf(
        fieldAccess(definingClass = "Lcom/bytedance/touchpoint/api/model/ProfileActivityIcon;"),
        checkCast("Lcom/bytedance/tux/icon/TuxIconView;"),
        methodCall(
            definingClass = "Landroid/view/View;",
            name = "setId",
            parameters = listOf("I"),
            returnType = "V",
        ),
    ),
)

// Tako AI suppression fingerprints (HushFeed 47.9.3)

object TakoAiFeedButtonSetVisibleFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    strings = listOf("right_container_chat_gpt"),
    custom = {
        declaredClass { className("TakoAssem", StringMatchType.EndsWith) }
    },
)

object TakoTopIconCreateFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/tako/feed/topicon/TakoTopIconAssem;",
    name = "onCreate",
    returnType = "V",
    parameters = emptyList(),
)

object TakoAskBarBindFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/tako/detail/keyframe/ui/TakoDetailKeyFrameBottomAssemAssem;",
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(checkCast(VIDEO_ITEM_PARAMS_DESC)),
)

object TakoAskBarTriggerBindFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/tako/detail/keyframe/ui/TakoDetailKeyFrameBottomTrigger;",
    returnType = "V",
    parameters = listOf(VIDEO_ITEM_PARAMS_DESC),
)

object TakoFeedTriggerBindFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/assem/tikbot/TakoTrigger;",
    returnType = "V",
    parameters = listOf(VIDEO_ITEM_PARAMS_DESC),
)

object TakoFeedTriggerRoofBindFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/assem/tikbot/TakoTriggerRoof;",
    returnType = "V",
    parameters = listOf(VIDEO_ITEM_PARAMS_DESC),
)

object TakoRightBottomFixedEntranceBindFingerprint : Fingerprint(
    definingClass = "${TAKO_RIGHT_BOTTOM_ENTRANCE}TakoRightBottomFixedEntrance;",
    returnType = "V",
    parameters = listOf(VIDEO_ITEM_PARAMS_DESC),
)

object TakoRightBottomInCellEntranceBindFingerprint : Fingerprint(
    definingClass = "${TAKO_RIGHT_BOTTOM_ENTRANCE}TakoRightBottomInCellEntrance;",
    returnType = "V",
    parameters = listOf(VIDEO_ITEM_PARAMS_DESC),
)

// TikTok 48.3.2 replaced the in-cell Tako entrance with TakoRightBottomFixedEntranceOpt (Object -> VideoItemParams).
private const val TAKO_OPT_CLASS =
    "com.ss.android.ugc.aweme.tako.otherpage.feed.mainentrance.opt.TakoRightBottomFixedEntranceOpt"

val takoRightBottomOptBindMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass(TAKO_OPT_CLASS)
            returnType = "void"
            paramTypes(listOf("java.lang.Object"))
        }
    }.filter { method ->
        val first = method.instructions.firstOrNull()
        first != null &&
            Opcode.fromInt(first.opcode) == Opcode.CHECK_CAST &&
            first.classRef?.descriptor == VIDEO_ITEM_PARAMS_DESC
    }
}

object TakoSearchBubbleInflateFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/search/pages/middlepage/takoentrance/ui/TakoSingleRoundButtonAssem;",
    isStatic = false,
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/view/ViewStub;"),
)

object TakoSearchPillInflateFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/search/pages/middlepage/takoentrance/ui/MixedRoundFloatingButtonAssem;",
    isStatic = false,
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/view/ViewStub;"),
)

object TakoCommentTopBarCanShowFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/tako/detail/related/TakoCommentTopBarServiceImpl;",
    name = "canShow",
    returnType = "Z",
    custom = {
        paramCount(5)
    },
)

// HushFeed #713: "Share with" bar under feed videos (QuickShareButtonTrigger mount question).
private const val BASE_CELL_TRIGGER_CLASS =
    "com.ss.android.ugc.feed.platform.cell.BaseCellTriggerComponent"
private const val QUICK_SHARE_TRIGGER_CLASS =
    "com.ss.android.ugc.aweme.internalshare.impl.feedquickshare.QuickShareButtonTrigger"
private const val VIDEO_ITEM_PARAMS_CLASS =
    "com.ss.android.ugc.aweme.feed.model.VideoItemParams"

val quickShareBarMountMethods = findMethodListDirect {
    val questionName = findMethod {
        matcher {
            declaredClass(BASE_CELL_TRIGGER_CLASS)
            returnType = "boolean"
            paramTypes(listOf(VIDEO_ITEM_PARAMS_CLASS))
        }
    }.filter { (it.accessFlags and DexAccessFlags.ABSTRACT) != 0 }
        .singleOrNull()
        ?.name
        ?: return@findMethodListDirect emptyList()

    findMethod {
        matcher {
            declaredClass(QUICK_SHARE_TRIGGER_CLASS)
            name = questionName
            returnType = "boolean"
            paramTypes(listOf(VIDEO_ITEM_PARAMS_CLASS))
        }
    }.filter { (it.accessFlags and DexAccessFlags.ABSTRACT) == 0 }
        .singleOrNull()
        ?.let(::listOf)
        .orEmpty()
}

// HushFeed #695: Promote offers on your own videos (CommercePromoteService).
private const val COMMERCE_PROMOTE_SERVICE_DESC =
    "Lcom/ss/android/ugc/aweme/commercialize/promote/service/CommercePromoteService;"

object PromoteBannerCheckFingerprint : Fingerprint(
    definingClass = COMMERCE_PROMOTE_SERVICE_DESC,
    returnType = "Z",
    parameters = listOf(AWEME_DESC, "Ljava/lang/Boolean;", "Ljava/lang/String;", "Ljava/lang/String;"),
    strings = listOf("bottom_banner", "no_entrance"),
)

object PromoteButtonCheckFingerprint : Fingerprint(
    definingClass = COMMERCE_PROMOTE_SERVICE_DESC,
    returnType = "Z",
    parameters = listOf(AWEME_DESC, "Ljava/lang/String;", "Ljava/lang/String;"),
    strings = listOf("bottom_button", "no_entrance"),
)

object PromotePostPushFingerprint : Fingerprint(
    definingClass = COMMERCE_PROMOTE_SERVICE_DESC,
    returnType = "Z",
    parameters = listOf("L", AWEME_DESC, "Ljava/lang/String;"),
    strings = listOf("promote_post_push_list"),
)

// HushFeed #647: "+ Add college" pill on your own profile header.
object ProfileAddSchoolViewFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/profile/platform/business/header/business/bio/business/school/ProfileHeaderAddSchoolComponent;",
    returnType = "Landroid/view/View;",
    parameters = listOf("Lcom/ss/android/ugc/profile/platform/base/data/ProfileComponentUIConfig;"),
)

// HushFeed #697: TikTok Minis rich icon card in your profile menu.
object ProfileMinisCardViewFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/profile/business/profile/menu/business/content/minis/ContentCellRichCardUIComponent;",
    returnType = "Landroid/view/View;",
    parameters = listOf("Lcom/ss/android/ugc/profile/platform/base/data/ProfileComponentUIConfig;"),
)

// HushFeed #777: Hide "See translation" / "See original" link under captions.
val captionSameLanguageMethod = findMethodDirect {
    findMethod {
        matcher {
            accessFlags(DexAccessFlags.STATIC)
            returnType = "boolean"
            paramTypes(listOf("com.ss.android.ugc.aweme.feed.model.Aweme"))
        }
    }.single { method ->
        val called = method.invokes.map { it.name }.toSet()
        "getPhotoTitleLanguageCode" in called && "getDescLanguage" in called
    }
}

object CaptionLinkStateFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L"),
    strings = listOf("updateSeeXXXButtonText, not show translate button, state:"),
)

val captionTranslationRowMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass("com.ss.android.ugc.aweme.translation.ui.TranslationStatusAssem")
            returnType = "void"
        }
    }.single { method ->
        val p = method.paramTypeNames
        p.size == 5 && p[1] == "boolean" && p[4] == "android.view.View"
    }
}

// HushFeed #777: Keep caption search words plain (without dotted links).
val captionFinishMethod = findMethodDirect {
    findMethod {
        matcher {
            accessFlags(DexAccessFlags.STATIC)
            returnType = "java.lang.CharSequence"
            usingStrings("TRANSLATED")
        }
    }.single { method ->
        val p = method.paramTypeNames
        p.size >= 8 &&
            p.take(6) == listOf(
                "java.lang.CharSequence",
                "android.content.Context",
                "com.ss.android.ugc.aweme.feed.model.Aweme",
                "java.util.List",
                "java.lang.String",
                "boolean",
            ) &&
            p.takeLast(2) == listOf("boolean", "int")
    }
}
