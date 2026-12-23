package io.github.nexalloy.hxreborn.morphe.terabox

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterImmediately
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterWithin
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.StringComparisonType
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.methodCall
import io.github.nexalloy.morphe.opcode
import io.github.nexalloy.morphe.string
import org.luckypray.dexkit.DexAccessFlags

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

private const val VIP_INFO = "Lcom/dubox/drive/vip/model/VipInfo;"
private const val REQUEST_COMMON_PARAMS = "Lcom/dubox/drive/kernel/architecture/net/RequestCommonParams;"
private const val REQUEST_COMMON_PARAMS_CREATOR =
    "Lcom/dubox/drive/kernel/architecture/net/RequestCommonParams\$RequestCommonParamsCreator;"
private const val MAIN_ACTIVITY = "Lcom/dubox/drive/ui/MainActivity;"
private const val VIDEO_PLAYER_ACTIVITY = "Lcom/dubox/drive/ui/preview/video/pageC/VideoPlayerCActivity;"
private const val SERVER_RESPONSE = "Lcom/dubox/drive/home/homecard/server/response/"
private const val CONNECTIVITY_MANAGER = "Landroid/net/ConnectivityManager;"
private const val NETWORK_CAPABILITIES = "Landroid/net/NetworkCapabilities;"

// =============================================================================
// 1. Hide Ads & Privilege Gate
// =============================================================================

internal object HasPrivilegeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(definingClass = VIP_INFO, name = "getPrivileges"),
        methodCall(
            definingClass = "Lcom/dubox/drive/vip/domain/job/server/response/PrivilegeInfo;",
            name = "getType",
        ),
        methodCall(
            definingClass = "Lcom/dubox/drive/vip/domain/job/server/response/PrivilegeInfo;",
            name = "isValid",
        ),
    ),
)

// =============================================================================
// 2. Hide Video Recommendations
// =============================================================================

internal val videoRecommendationsMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass("com.dubox.drive.ui.preview.video.pageC.VideoPlayerCViewModel")
            accessFlags(DexAccessFlags.PRIVATE or DexAccessFlags.FINAL)
            returnType = "void"
        }
    }.filter { method ->
        (method.accessFlags and NON_CONCRETE_MASK) == 0 &&
            method.invokes.any { it.className == "kotlin.collections.CollectionsKt" && it.name == "take" }
    }.distinctBy { it.descriptor }
}

// =============================================================================
// 3. Fix Transfers Over VPN
// =============================================================================

internal object NetworkConnectedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        methodCall(definingClass = "Landroid/content/Context;", name = "getApplicationContext"),
        methodCall(definingClass = CONNECTIVITY_MANAGER, name = "getActiveNetwork"),
        methodCall(definingClass = CONNECTIVITY_MANAGER, name = "getNetworkCapabilities"),
        methodCall(definingClass = NETWORK_CAPABILITIES, name = "hasTransport"),
    ),
)

// =============================================================================
// 4. Unlock Premium Plus (Client-Side + Server Membership Preservation)
// =============================================================================

internal object VipInfoIsVipFingerprint : Fingerprint(
    definingClass = VIP_INFO,
    name = "isVip",
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(fieldAccess(type = "Z")),
)

internal val vipInfoServerIsVipField = findFieldDirect {
    VipInfoIsVipFingerprint.instructionMatches.first().instruction.fieldRef!!
}

internal object VipInfoLevelFingerprint : Fingerprint(
    definingClass = VIP_INFO,
    name = "getVipLevel",
    returnType = "I",
    parameters = emptyList(),
    filters = listOf(fieldAccess(type = "I")),
)

internal val vipInfoServerVipLevelField = findFieldDirect {
    VipInfoLevelFingerprint.instructionMatches.first().instruction.fieldRef!!
}

internal object VipInfoIdentityFingerprint : Fingerprint(
    definingClass = VIP_INFO,
    name = "getVipIdentity",
    returnType = "I",
    parameters = emptyList(),
)

internal object NamedPrivilegeCheckFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/vip/manager/VipRightsManager;",
    returnType = "Z",
    parameters = listOf("Ljava/lang/String;"),
    strings = listOf("vip_can_use_all_privilege"),
)

internal object VideoUploadPremiumSwitchFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("upload_video_premium_switch"),
)

internal object PlaybackSpeedFreeLimitFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/remoteconfig/PlayerSpeedMultiplierConfig;",
    name = "getFreeLimit",
    returnType = "D",
    parameters = emptyList(),
)

internal object PremiumResolutionThresholdFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "I",
    parameters = emptyList(),
    strings = listOf("VideoURL"),
)

internal object CurrentVipInfoFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = VIP_INFO,
    parameters = emptyList(),
    filters = listOf(
        fieldAccess(type = VIP_INFO, opcode = Opcode.SGET_OBJECT),
        opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately()),
    ),
)

internal object ReportedVipStatusFingerprint : Fingerprint(
    definingClass = REQUEST_COMMON_PARAMS,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(methodCall(definingClass = REQUEST_COMMON_PARAMS_CREATOR, name = "isVip")),
)

internal object VipTypeQueryParameterFingerprint : Fingerprint(
    filters = listOf(
        string("vip_type"),
        methodCall(
            definingClass = REQUEST_COMMON_PARAMS,
            parameters = emptyList(),
            returnType = "Ljava/lang/String;",
            location = MatchAfterImmediately(),
        ),
        methodCall(name = "addQueryParameter", location = MatchAfterWithin(1)),
    ),
)

internal val reportedVipTypeMethod = findMethodDirect {
    VipTypeQueryParameterFingerprint.instructionMatches[1].instruction.methodRef!!
}

internal object PlayerDownloadResolutionChoiceFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/ui/preview/video/pageC/manger/VideoDownloadResolutionCView;",
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    strings = listOf("videoDownloadQuality"),
)

internal object FileDownloadResolutionChoiceFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/files/ui/cloudfile/dialog/DownloadVideoResolutionViewAdapter;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "I",
    parameters = emptyList(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, type = "I"),
        opcode(Opcode.RETURN, location = MatchAfterImmediately()),
    ),
)

internal object TransferRetryResolutionFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("[J"),
    strings = listOf("state=106", "resolution_type"),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/content/ContentProviderOperation\$Builder;",
            name = "withValues",
        ),
    ),
)

// =============================================================================
// 5. Hide Promotions
// =============================================================================

internal object VipStatusSectionFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string(
            "com.dubox.drive.mine.cmm.ui.aboutme.VipStatusSection (VipStatusSection.kt:",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

internal object CreditsUnlockDividerFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string(
            "com.dubox.drive.mine.cmm.ui.aboutme.CreditsUnlockDivider (VipStatusSection.kt:",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

internal object OperationCardFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string(
            "com.dubox.drive.mine.cmm.ui.aboutme.OperationCard (OperationCard.kt:",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

internal object HomeCardVisibilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Ljava/lang/String;", "I"),
    strings = listOf("cardId"),
    filters = listOf(methodCall(definingClass = "Lcom/dubox/drive/ads/AdManager;")),
)

internal object ActivityPopupFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("${SERVER_RESPONSE}FloatWindowData;", "Landroidx/fragment/app/FragmentActivity;"),
)

internal object DiscountPopupFingerprint : Fingerprint(
    definingClass = MAIN_ACTIVITY,
    returnType = "V",
    parameters = listOf("${SERVER_RESPONSE}PopupResponse;"),
)

internal object CouponPopupFingerprint : Fingerprint(
    definingClass = MAIN_ACTIVITY,
    name = "showCouponDialog",
    returnType = "V",
    parameters = emptyList(),
)

internal object VipGuidePopupFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(
        "Landroidx/fragment/app/FragmentActivity;",
        "Lcom/dubox/drive/vip/domain/job/server/response/MainVipPopupResponse;",
    ),
)

internal object NewUserGiftPopupFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "Landroidx/fragment/app/FragmentManager;"),
    strings = listOf("is_first_launch_space_manager"),
)

internal object VideoPlayerUpsellFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/ui/preview/video/pageC/VideoPlayerCViewModel;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroidx/lifecycle/LifecycleOwner;"),
    filters = listOf(methodCall(definingClass = "Lcom/dubox/drive/ads/AdManager;")),
)

internal object PremiumPopupLimitFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.DECLARED_SYNCHRONIZED),
    returnType = "Z",
    parameters = listOf("Lcom/dubox/drive/vip/manager/VipPopupScene;"),
    strings = listOf("premium_popup_limit_intercept"),
)

internal object AccelerateToastFingerprint : Fingerprint(
    definingClass = VIDEO_PLAYER_ACTIVITY,
    name = "showAccelerateToast",
    returnType = "V",
    parameters = emptyList(),
)

internal object AccelerateTrialToastFingerprint : Fingerprint(
    definingClass = VIDEO_PLAYER_ACTIVITY,
    name = "showAccelerateTrialToast",
    returnType = "V",
    parameters = emptyList(),
)

internal object WebPlayerStutterGuideFingerprint : Fingerprint(
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("hijack_stuck_guide_view"),
)

internal object SpeedUpSheetAutoShowFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(
        string("na_sniffer_dialog_auto_show"),
        opcode(Opcode.INVOKE_VIRTUAL, location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
    ),
)

internal val speedUpSheetAutoShowGetterMethod = findMethodDirect {
    SpeedUpSheetAutoShowFingerprint.instructionMatches[1].instruction.methodRef!!
}

internal object FloatWindowUpdateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/util/Map;"),
    strings = listOf("floatWindowDataMap"),
)

internal object SearchOperationEntryFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Lcom/dubox/drive/files/domain/SearchOperationData;",
    parameters = emptyList(),
)

// =============================================================================
// 6. Remove Recent Panel
// =============================================================================

internal object HomeCardFragmentFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("home_shortcut_tab_edit_click"),
)

internal object HomeCardViewCreatedFingerprint : Fingerprint(
    classFingerprint = HomeCardFragmentFingerprint,
    name = "onViewCreated",
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
)

internal object HomeCardResumeFingerprint : Fingerprint(
    classFingerprint = HomeCardFragmentFingerprint,
    name = "onResume",
    returnType = "V",
    parameters = emptyList(),
)

// =============================================================================
// 7. Hide Home Shortcuts
// =============================================================================

private fun shortcutConfigFilters(configKey: String) = listOf(
    string(configKey),
    methodCall(parameters = listOf("Ljava/lang/String;"), returnType = "Ljava/lang/String;"),
    opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
    opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately()),
)

internal object ShortcutConfigHomeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
    filters = shortcutConfigFilters("na_ai_new_home_search_tool_lv1"),
)

internal object ShortcutConfigMoreFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
    filters = shortcutConfigFilters("na_ai_new_home_search_tool_lv2"),
)

internal object ShortcutConfigSearchFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
    filters = shortcutConfigFilters("na_ai_search_tool_config_new_convenience"),
)

// =============================================================================
// 8. Download Generated AI Files
// =============================================================================

internal object WebViewSetupFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/business/widget/webview/BaseWebViewFragment;",
    accessFlags = listOf(AccessFlags.PRIVATE),
    returnType = "V",
    parameters = emptyList(),
    filters = listOf(methodCall(definingClass = "Landroid/webkit/WebView;", name = "setDownloadListener")),
)

internal object WebPageFinishedFingerprint : Fingerprint(
    definingClass = "Lcom/dubox/drive/business/widget/webview/client/CommonWebClient;",
    name = "onPageFinished",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("Landroid/webkit/WebView;", "Ljava/lang/String;"),
)
