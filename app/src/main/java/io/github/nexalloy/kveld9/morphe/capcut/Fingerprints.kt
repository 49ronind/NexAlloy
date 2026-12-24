package io.github.nexalloy.kveld9.morphe.capcut

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.StringComparisonType
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import io.github.nexalloy.morphe.string
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.MethodData

private const val NON_CONCRETE_MASK = DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

private fun MethodData.references(token: String): Boolean =
    invokes.any { it.descriptor.contains(token) } ||
        instructions.any { ins ->
            ins.methodRef?.descriptor?.contains(token) == true ||
                ins.fieldRef?.descriptor?.contains(token) == true ||
                ins.classRef?.descriptor?.contains(token) == true
        }

// =============================================================================
// 1. Unlock Premium
// =============================================================================

object SubscribeImplIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/vega/subscribe/SubscribeImpl;",
    name = "isVip",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object PayVipImplIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lemon/editor/proxy/PayVipImpl;",
    name = "isVip",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object UserVipInfoIsVipUserFingerprint : Fingerprint(
    definingClass = "Lcom/lm/components/subscribe/config/UserVipInfo;",
    name = "isVipUser",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object UserVipInfoGetFlagFingerprint : Fingerprint(
    definingClass = "Lcom/lm/components/subscribe/config/UserVipInfo;",
    name = "getFlag",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object UserDetailInfoIsVipUserFingerprint : Fingerprint(
    definingClass = "Lcom/lemon/lv/clipmonetize/data/UserDetailInfo;",
    name = "isVipUser",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object UserDetailInfoGetFlagFingerprint : Fingerprint(
    definingClass = "Lcom/lemon/lv/clipmonetize/data/UserDetailInfo;",
    name = "getFlag",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object VipUserServiceImplIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/vega/subscription/legacy/service/VipUserServiceImpl;",
    name = "isVip",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object SubscribeCloudImplIsVipFingerprint : Fingerprint(
    definingClass = "Lcom/lemon/editor/proxy/SubscribeCloudImpl;",
    name = "isVip",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

private const val BUSINESS_MANAGER_CLASS = "com.lemon.lv.clipmonetize.wrapper.BusinessManager"
private const val BENEFIT_RESOURCE_CLASS = "com.lemon.lv.clipmonetize.wrapper.BenefitResource"

val businessManagerVipGateMethods = findMethodListDirect {
    val candidates = findMethod {
        matcher {
            declaredClass(BUSINESS_MANAGER_CLASS)
            returnType = "boolean"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    buildList {
        candidates.firstOrNull {
            it.paramCount == 0 && (it.references("RightLevel") || it.references("isAnyVIP"))
        }?.let(::add)
        candidates.firstOrNull {
            it.paramCount == 0 &&
                it.references("UserViewModel") &&
                !it.references("isAnyVIP") &&
                !it.references("RightLevel") &&
                // Skip bitmask checks like A() ((h & 0x2) != 0); target the full h != 0 VIP gate (D()).
                it.instructions.none { ins -> ins.opcodeEnum == Opcode.AND_INT_LIT8 }
        }?.let(::add)
        candidates.firstOrNull {
            it.paramTypeNames == listOf("boolean") &&
                ((it.references("RightType") && it.references("RightLevel")) ||
                    it.references("UserViewModel"))
        }?.let(::add)
        candidates.firstOrNull {
            it.paramTypeNames == listOf(BENEFIT_RESOURCE_CLASS) &&
                it.references("getQuotaLeft") && !it.references("isLimitCount")
        }?.let(::add)
        candidates.firstOrNull {
            it.paramTypeNames == listOf(BENEFIT_RESOURCE_CLASS) && it.references("isLimitCount")
        }?.let(::add)
        candidates.firstOrNull {
            it.paramTypeNames == listOf(BENEFIT_RESOURCE_CLASS, "boolean") &&
                it.references("supportTourist")
        }?.let(::add)
    }.distinctBy { it.descriptor }
}

// =============================================================================
// 2. Unlock Ultra HD Export
// =============================================================================

private const val ULTRA_HD_BIZ_TYPE =
    "com.vega.subscriptionapi.biz.function.ITemplateExportUltraHdBusinessFunction"

val ultraHdExportGateMethods = findMethodListDirect {
    val holderClasses = findMethod {
        matcher {
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.STATIC)
            returnType = ULTRA_HD_BIZ_TYPE
            paramCount = 0
        }
    }.map { it.declaredClassName }.distinct()

    val anchored = holderClasses.flatMap { cls ->
        findMethod {
            matcher {
                declaredClass(cls)
                accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.STATIC)
                returnType = "boolean"
                paramCount = 0
            }
        }.filter {
            (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
                !it.references("LvOneClickExportUltraHdPosition") &&
                (it.references("ITemplateExportUltraHdBusinessFunction") ||
                    it.references("LvOneClickExportUltraHdConfigs"))
        }
    }.distinctBy { it.descriptor }

    if (anchored.isNotEmpty()) {
        anchored
    } else {
        val byUltraHd = findMethod {
            matcher {
                accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.STATIC)
                returnType = "boolean"
                paramCount = 0
                addInvoke {
                    declaredClass {
                        className("ITemplateExportUltraHdBusinessFunction", StringMatchType.Contains)
                    }
                }
            }
        }
        val byOneClick = findMethod {
            matcher {
                accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.STATIC)
                returnType = "boolean"
                paramCount = 0
                addInvoke {
                    declaredClass {
                        className("LvOneClickExportUltraHdConfigs", StringMatchType.Contains)
                    }
                }
            }
        }
        (byUltraHd + byOneClick)
            .filter {
                (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
                    !it.references("LvOneClickExportUltraHdPosition")
            }
            .distinctBy { it.descriptor }
    }
}

private const val RESOLUTION_BIZ_CLASS = "com.vega.subscription.biz.function.ResolutionBusinessFunction"

// Regular-edit 1080p/2K/4K VIP gate (checks SubscribeStrategy.featureLevel().isAnyVIP(), bypassing BusinessManager.G/C).
val resolutionVipRequiredMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(RESOLUTION_BIZ_CLASS)
            returnType = "boolean"
            paramTypes(listOf(BENEFIT_RESOURCE_CLASS))
        }
    }.filter {
        (it.accessFlags and NON_CONCRETE_MASK) == 0 &&
            it.references("getSubscribeStrategy") &&
            it.references("featureLevel") &&
            it.references("isAnyVIP") &&
            !it.references("VipEntranceConfig")
    }.single()
}

// =============================================================================
// 3. Remove Watermark
// =============================================================================

private const val WATERMARK_BIZ_CLASS_NAME = "com.vega.subscription.biz.function.WatermarkBusinessFunction"
private const val WATERMARK_SCENE_PARAMS_CLASS = "com.vega.subscriptionapi.biz.function.WatermarkSceneParams"

private enum class CapCutLayout { V203, V205, V206, V207 }

private fun detectCapCutLayout(candidates: List<MethodData>): CapCutLayout? = when {
    candidates.any { it.name == "G4" && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS) } ->
        CapCutLayout.V207
    candidates.any { it.name == "F4" && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS) } ->
        CapCutLayout.V206
    candidates.any { it.name == "D4" && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS) } ->
        CapCutLayout.V205
    candidates.any { it.name == "C4" && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS) } ->
        CapCutLayout.V203
    else -> null
}

private fun DexKitBridge.detectCapCutLayout(): CapCutLayout? =
    detectCapCutLayout(
        findMethod {
            matcher {
                declaredClass(WATERMARK_BIZ_CLASS_NAME)
                accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
                returnType = "boolean"
                paramTypes(listOf(WATERMARK_SCENE_PARAMS_CLASS))
            }
        }
    )

val watermarkRemovalTrueMethods = findMethodListDirect {
    val candidates = findMethod {
        matcher {
            declaredClass(WATERMARK_BIZ_CLASS_NAME)
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
            returnType = "boolean"
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    val layout = detectCapCutLayout(candidates) ?: return@findMethodListDirect emptyList()
    val scenePrimary = when (layout) {
        CapCutLayout.V207 -> "G4"
        CapCutLayout.V206 -> "F4"
        CapCutLayout.V205 -> "D4"
        CapCutLayout.V203 -> "C4"
    }
    val sceneSecondary = when (layout) {
        CapCutLayout.V207 -> "M0"
        CapCutLayout.V206 -> "N0"
        CapCutLayout.V205, CapCutLayout.V203 -> "P0"
    }
    val benefitPrimary = when (layout) {
        CapCutLayout.V207 -> "H4"
        CapCutLayout.V206 -> "G4"
        CapCutLayout.V205 -> "E4"
        CapCutLayout.V203 -> "D4"
    }
    val benefitWithContext = when (layout) {
        CapCutLayout.V207 -> "J4"
        CapCutLayout.V206 -> "I4"
        CapCutLayout.V205 -> "G4"
        CapCutLayout.V203 -> "F4"
    }
    val benefitSecondary = when (layout) {
        CapCutLayout.V207 -> "A4"
        CapCutLayout.V206 -> "z4"
        CapCutLayout.V205 -> "x4"
        CapCutLayout.V203 -> "w4"
    }

    buildList {
        candidates.firstOrNull {
            it.name == scenePrimary && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS)
        }?.let(::add)
        candidates.firstOrNull {
            it.name == sceneSecondary && it.paramTypeNames == listOf(WATERMARK_SCENE_PARAMS_CLASS)
        }?.let(::add)
        candidates.firstOrNull {
            it.name == benefitPrimary && it.paramTypeNames == listOf(BENEFIT_RESOURCE_CLASS)
        }?.let(::add)
        candidates.firstOrNull {
            it.name == benefitWithContext &&
                it.paramCount == 2 &&
                it.paramTypeNames.getOrNull(1) == BENEFIT_RESOURCE_CLASS
        }?.let(::add)
        candidates.firstOrNull {
            it.name == benefitSecondary && it.paramTypeNames == listOf(BENEFIT_RESOURCE_CLASS)
        }?.let(::add)
    }.distinctBy { it.descriptor }
}

val watermarkDefaultFalseMethods = findMethodListDirect {
    val targetName = when (detectCapCutLayout()) {
        CapCutLayout.V207, CapCutLayout.V206 -> "D2"
        CapCutLayout.V205 -> "B2"
        CapCutLayout.V203 -> "A2"
        null -> return@findMethodListDirect emptyList()
    }
    findMethod {
        matcher {
            declaredClass(WATERMARK_BIZ_CLASS_NAME)
            name = targetName
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.FINAL)
            returnType = "boolean"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
        .distinctBy { it.descriptor }
}

object EditConfigEndingFingerprint : Fingerprint(
    definingClass = "Lcom/lemon/lv/editor/EditConfig;",
    name = "k",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

// =============================================================================
// 4. Unlock Premium Templates
// =============================================================================

private const val CUTSAME_PURCHASE_VM_CLASS = "com.vega.libcutsame.viewmodel.CutSamePurchaseViewModel"

val cutSameTemplateTrueMethods = findMethodListDirect {
    val candidates = findMethod {
        matcher {
            declaredClass(CUTSAME_PURCHASE_VM_CLASS)
            returnType = "boolean"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    buildList {
        candidates.firstOrNull {
            it.references("IGeneralTemplatePaidExportFunction") &&
                !it.references("IBusinessTemplateExportFunction")
        }?.let(::add)
        candidates.firstOrNull {
            it.references("IBusinessTemplateExportFunction")
        }?.let(::add)
        candidates.firstOrNull {
            it.references("TemplateEditorRepo")
        }?.let(::add)
    }.distinctBy { it.descriptor }
}

val cutSameTemplateFalseMethods = findMethodListDirect {
    val candidates = findMethod {
        matcher {
            declaredClass(CUTSAME_PURCHASE_VM_CLASS)
            returnType = "boolean"
            paramCount = 0
        }
    }.filter { (it.accessFlags and NON_CONCRETE_MASK) == 0 }
    buildList {
        candidates.firstOrNull { it.references("isPaidExportTemplate") }?.let(::add)
        candidates.firstOrNull { it.references("CommerceRewardAdInfo") }?.let(::add)
    }.distinctBy { it.descriptor }
}

// =============================================================================
// 5. Bypass Effects Region Restriction
// =============================================================================

private const val EFFECT_BUILDER_DESC = "Lcom/ss/android/ugc/effectmanager/EffectConfiguration\$Builder;"
private const val EFFECT_CONFIG_DESC = "Lcom/ss/android/ugc/effectmanager/EffectConfiguration;"

object EffectBuilderPlatformFingerprint : Fingerprint(
    definingClass = EFFECT_BUILDER_DESC,
    name = "platform",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = EFFECT_BUILDER_DESC,
    parameters = listOf("Ljava/lang/String;"),
)

object EffectBuilderDeviceIdFingerprint : Fingerprint(
    definingClass = EFFECT_BUILDER_DESC,
    name = "deviceId",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = EFFECT_BUILDER_DESC,
    parameters = listOf("Ljava/lang/String;"),
)

object EffectConfigSetDeviceIdFingerprint : Fingerprint(
    definingClass = EFFECT_CONFIG_DESC,
    name = "setDeviceId",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
)

// =============================================================================
// 6. Bypass GeoBlock Region Restriction
// =============================================================================

private const val GEOBLOCK_CONFIG_DESC = "Lcom/vega/core/privacy/fbv/geoblock/GeoBlockConfig;"

object GeoBlockGetCertBlocksFingerprint : Fingerprint(
    definingClass = GEOBLOCK_CONFIG_DESC,
    name = "getCertBlocks",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object GeoBlockGetDockBlocksFingerprint : Fingerprint(
    definingClass = GEOBLOCK_CONFIG_DESC,
    name = "getDockBlocks",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object GeoBlockGetEntranceBlocksFingerprint : Fingerprint(
    definingClass = GEOBLOCK_CONFIG_DESC,
    name = "getEntranceBlocks",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object GeoBlockGetPageBlocksFingerprint : Fingerprint(
    definingClass = GEOBLOCK_CONFIG_DESC,
    name = "getPageBlocks",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object GeoBlockGetSchemeBlocksFingerprint : Fingerprint(
    definingClass = GEOBLOCK_CONFIG_DESC,
    name = "getSchemeBlocks",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

// =============================================================================
// 7. VPN & Proxy Compatibility
// =============================================================================

val networkUtilsVpnMethod = findMethodDirect {
    val candidates = findMethod {
        matcher {
            declaredClass("com.vega.infrastructure.util.NetworkUtils")
            accessFlags(DexAccessFlags.PUBLIC or DexAccessFlags.STATIC)
            returnType = "boolean"
            paramCount = 0
        }
    }
    val semantic = candidates.filter {
        it.references("NetworkInterface") ||
            it.references("hasTransport") ||
            it.references("NetworkCapabilities") ||
            it.references("checkIsVpnOn")
    }
    if (semantic.size == 1) {
        semantic.single()
    } else {
        val targetName = when (detectCapCutLayout()) {
            CapCutLayout.V207, CapCutLayout.V206 -> "h"
            CapCutLayout.V205 -> "l"
            CapCutLayout.V203 -> "g"
            null -> error("Unknown CapCut layout for NetworkUtils VPN fallback")
        }
        candidates.single { it.name == targetName }
    }
}

object DeviceUtilsWifiProxyFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/common/utility/DeviceUtils;",
    name = "isWifiProxy",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
)

object ChromiumCheckVpnFingerprint : Fingerprint(
    definingClass = "Lcom/ttnet/org/chromium/net/AndroidNetworkLibrary;",
    name = "checkIsVpnOn",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = emptyList(),
)

// =============================================================================
// 8. Skip Unsafe-Package Warning
// =============================================================================

object LynxSchemaConfigInitFingerprint : Fingerprint(
    definingClass = "Lcom/vega/lynx/LynxSchemaConfig;",
    name = "<init>",
    strings = listOf(string("image_lynx_global_unsafe_pkg_modal", StringComparisonType.CONTAINS)),
)

object DeeplinkActivityOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/vega/launcher/precondition/DeeplinkActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

object LynxActivityOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/vega/main/LynxActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

// =============================================================================
// 9. Bypass Anti-Hook / Cracking Checks
// =============================================================================

object GodzillaHookedTagFingerprint : Fingerprint(
    definingClass = "Lcom/vega/launcher/godzilla/GodzillaHookedTagManager;",
    name = "a",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = emptyList(),
)

object CrackingVerdictPersistFingerprint : Fingerprint(
    definingClass = "Lcom/vega/launcher/network/interceptors/CrackingInterceptor;",
    name = "c",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    strings = listOf("isCracking", "crackCode"),
)

object CrackingDialogRenderFingerprint : Fingerprint(
    definingClass = "Lcom/vega/launcher/network/interceptors/CrackingInterceptor\$showGlobalSecurityDialog\$1;",
    name = "invoke",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = emptyList(),
    strings = listOf("lynx_overlay_id"),
)

object TemplateFeedCrackingInterceptFingerprint : Fingerprint(
    definingClass = "Lcom/xt/retouch/applauncher/core/interceptor/CrackingInterceptor;",
    name = "intercept",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Lcom/bytedance/retrofit2/SsResponse;",
    parameters = listOf("Lcom/bytedance/retrofit2/intercept/Interceptor\$Chain;"),
)

object JniToastShowApkErrorFingerprint : Fingerprint(
    definingClass = "Lcom/xt/retouch/baseui/JniToast;",
    name = "showApkError",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
)

object PainterInjectSignatureBlFingerprint : Fingerprint(
    definingClass = "Lcom/xt/retouch/painter/PainterSdkImpl\$injectSignatureBl\$1;",
    name = "invoke",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
)

object PainterInitReportFingerprint : Fingerprint(
    definingClass = "Lcom/xt/retouch/painter/PainterSdkImpl\$init\$2;",
    name = "invokeSuspend",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
)

object PglSignatureCheckFingerprint : Fingerprint(
    definingClass = "Lcom/pgl/ssdk/t;",
    name = "g",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = emptyList(),
)

object PglSignatureValidateFingerprint : Fingerprint(
    definingClass = "Lcom/pgl/ssdk/t;",
    name = "d",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = emptyList(),
)

object VersionUpdateGateFingerprint : Fingerprint(
    definingClass = "Lcom/vega/main/update/VersionUpdateService;",
    name = "a",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

// =============================================================================
// 10. Block Telemetry & Trackers
// =============================================================================

object AppMeasurementLogEventFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/gms/measurement/AppMeasurement;",
    name = "logEventInternal",
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "Landroid/os/Bundle;"),
)

object TempStaticsNetInterceptorFingerprint : Fingerprint(
    definingClass = "Lcom/vega/launcher/network/interceptors/TempStaticsNetInterceptor;",
    name = "intercept",
    returnType = "Lcom/bytedance/retrofit2/SsResponse;",
    parameters = listOf("Lcom/bytedance/retrofit2/intercept/Interceptor\$Chain;"),
)

val appsFlyerDataflowMethods = findMethodListDirect {
    findMethod {
        matcher {
            usingStrings(listOf("DataflowID"), StringMatchType.Equals)
        }
    }.filter {
        val cls = it.className
        cls.startsWith("com.appsflyer.") ||
            cls.startsWith("com.vega.launcher.report.") ||
            cls.contains("AppsFlyer", ignoreCase = true)
    }
}

val appLogEventMethods = findMethodListDirect {
    findMethod {
        matcher {
            usingStrings(listOf("event_v3"), StringMatchType.Equals)
            returnType = "void"
        }
    }.filter {
        val cls = it.className
        cls.startsWith("com.bytedance.applog.") || cls.startsWith("com.ss.android.common.applog.")
    }
}

// =============================================================================
// 11. Disable CapCut Billing (Opt-In)
// =============================================================================

private const val BILLING_CLIENT_IMPL_CLASS = "com.android.billingclient.api.BillingClientImpl"

val billingLaunchFlowMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(BILLING_CLIENT_IMPL_CLASS)
            returnType = "com.android.billingclient.api.BillingResult"
            paramTypes(listOf("android.app.Activity", "com.android.billingclient.api.BillingFlowParams"))
        }
    }.single()
}

val billingStartConnectionMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(BILLING_CLIENT_IMPL_CLASS)
            returnType = "void"
            paramTypes(listOf("com.android.billingclient.api.BillingClientStateListener"))
        }
    }.single()
}

object BillingClientIsReadyFingerprint : Fingerprint(
    definingClass = "Lcom/android/billingclient/api/BillingClientImpl;",
    name = "g",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

val billingIsFeatureSupportedMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(BILLING_CLIENT_IMPL_CLASS)
            returnType = "com.android.billingclient.api.BillingResult"
            paramTypes(listOf("java.lang.String"))
        }
    }.single()
}

val billingQueryPurchasesMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass(BILLING_CLIENT_IMPL_CLASS)
            returnType = "void"
            paramTypes(
                listOf(
                    "com.android.billingclient.api.QueryPurchasesParams",
                    "com.android.billingclient.api.PurchasesResponseListener",
                ),
            )
        }
    }.single()
}

object GoogleBillingIsSupportGooglePayFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/pipo/iap/google/GoogleBillingService;",
    name = "isSupportGooglePay",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = emptyList(),
)

object GoogleBillingCheckSupportFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/pipo/iap/google/GoogleBillingService;",
    name = "checkGooglePaySupport",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Lcom/bytedance/pipo/service/manager/iap/IapChannelSupportResult;",
    parameters = emptyList(),
)

object GoogleIapExternalIsSupportGooglePayFingerprint : Fingerprint(
    definingClass = "Lcom/bytedance/pipo/iap/google/service/provider/GoogleIapExternalServiceProvider;",
    name = "isSupportGooglePay",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "Z",
    parameters = emptyList(),
)
