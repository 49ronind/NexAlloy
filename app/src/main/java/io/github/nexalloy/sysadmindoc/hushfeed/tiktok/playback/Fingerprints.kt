package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.playback

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.StrictQuery
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.enums.StringMatchType
import org.luckypray.dexkit.result.MethodData

object VideoEngineSetLoopingFingerprint : Fingerprint(
    definingClass = "Lcom/ss/ttvideoengine/TTVideoEngine;",
    name = "setLooping",
    returnType = "V",
    parameters = listOf("Z"),
)

@StrictQuery
object ShouldShowProgressBarFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Lcom/ss/android/ugc/aweme/feed/model/Aweme;"),
    filters = listOf(
        fieldAccess(
            definingClass = "Lcom/ss/android/ugc/aweme/feed/model/VideoControl;",
            name = "showProgressBar",
            opcode = Opcode.IGET,
        ),
    ),
)

val setSeekBarShowTypeMethod = findMethodDirect {
    findMethod {
        matcher {
            usingStrings("seekbar show type change, change to:")
        }
    }.single { it.paramTypeNames.lastOrNull() == "int" }
}

// --- Play Original Audio (HushFeed 48.0.4) ---

object AudioGetTtsInfosFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/model/Audio;",
    name = "getTtsInfos",
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
)

object AwemeGetTranslatedVideoFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/feed/model/Aweme;",
    name = "getTranslatedVideo",
    returnType = "Lcom/ss/android/ugc/aweme/feed/model/video/TranslatedVideo;",
    parameters = emptyList(),
)

object AudioLanguageSwitchFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/String;"),
    strings = listOf("Enter switchAudioLanguage, languageCode="),
)

// --- Play SDR Instead of HDR (HushFeed 48.0.4) ---

private const val PLAYER_MODELS_DESC = "Lcom/ss/android/ugc/playerkit/simapicommon/model/"

object PlayerConfigForceHdrOffFingerprint : Fingerprint(
    definingClass = "Lcom/ss/android/ugc/aweme/video/simplayer/PlayerConfigImpl;",
    name = "isForceHdrOff",
    parameters = emptyList(),
    returnType = "Z",
)

object SimVideoSetBitRateFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideo;",
    name = "setBitRate",
    parameters = listOf("Ljava/util/List;"),
    returnType = "V",
)

object SimVideoUrlModelSetBitRateFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideoUrlModel;",
    name = "setBitRate",
    parameters = listOf("Ljava/util/List;"),
    returnType = "V",
)

object SimVideoUrlModelSetDashVideoModelMapFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideoUrlModel;",
    name = "setDashVideoModelMap",
    parameters = listOf("Ljava/util/Map;"),
    returnType = "V",
)

object SimVideoUrlModelSetDashVideoModelStrFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideoUrlModel;",
    name = "setDashVideoModelStr",
    parameters = listOf("Ljava/lang/String;"),
    returnType = "V",
)

object SimVideoSetVideoModelMapFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideo;",
    name = "setVideoModelMap",
    parameters = listOf("Ljava/util/Map;"),
    returnType = "V",
)

object SimVideoSetVideoModelStrFingerprint : Fingerprint(
    definingClass = "${PLAYER_MODELS_DESC}SimVideo;",
    name = "setVideoModelStr",
    parameters = listOf("Ljava/lang/String;"),
    returnType = "V",
)

// App AB typed getters across both MAIN and TWIN AB classes (HushFeed df7934b / 13bdcfa).
// Identified purely by the 6 typed instance getter shapes carried together.
private const val APP_AB_NON_CONCRETE_MASK =
    DexAccessFlags.STATIC or DexAccessFlags.ABSTRACT or DexAccessFlags.NATIVE

private val APP_AB_REQUIRED_SHAPES = setOf(
    "boolean" to listOf("int", "java.lang.String", "boolean", "boolean"),
    "double" to listOf("double", "int", "java.lang.String", "boolean"),
    "float" to listOf("int", "java.lang.String", "boolean", "float"),
    "int" to listOf("int", "int", "java.lang.String", "boolean"),
    "long" to listOf("int", "long", "java.lang.String", "boolean"),
    "java.lang.String" to listOf("int", "java.lang.String", "java.lang.String", "boolean"),
)

private val APP_AB_INT_SHAPE = "int" to listOf("int", "int", "java.lang.String", "boolean")
private val APP_AB_BOOLEAN_SHAPE = "boolean" to listOf("int", "java.lang.String", "boolean", "boolean")

private fun org.luckypray.dexkit.DexKitBridge.findAppAbGettersByShape(
    targetShape: Pair<String, List<String>>,
): List<org.luckypray.dexkit.result.MethodData> {
    val doubleCandidates = findMethod {
        matcher {
            returnType = "double"
            paramTypes(listOf("double", "int", "java.lang.String", "boolean"))
        }
    }.filter { (it.accessFlags and APP_AB_NON_CONCRETE_MASK) == 0 }
        .map { it.declaredClassName }
        .toSet()

    return doubleCandidates.flatMap { cls ->
        val instanceMethods = findMethod {
            matcher {
                declaredClass(cls)
            }
        }.filter { (it.accessFlags and APP_AB_NON_CONCRETE_MASK) == 0 }

        val presentShapes = instanceMethods.map { it.returnTypeName to it.paramTypeNames }.toSet()
        if (APP_AB_REQUIRED_SHAPES.all { it in presentShapes }) {
            instanceMethods.filter { (it.returnTypeName to it.paramTypeNames) == targetShape }
        } else {
            emptyList()
        }
    }
}

val appAbIntGetterMethods = findMethodListDirect {
    findAppAbGettersByShape(APP_AB_INT_SHAPE)
}

val appAbBooleanGetterMethods = findMethodListDirect {
    findAppAbGettersByShape(APP_AB_BOOLEAN_SHAPE)
}

// --- Keep Offline Videos & For You Replay (HushFeed #123, #627) ---

object OfflineVideoLifetimeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "J",
    parameters = emptyList(),
    strings = listOf(
        "resolveExpiredIntervalMs: low-storage tier override=",
        "key_last_enter_offline_detail_timestamp",
    ),
)

object AutoAdjustBootFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("tryEvaluateOnBoot: DOWNGRADE triggered, target="),
)

object AutoAdjustRollbackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("rollbackToLegacyTier: "),
)

object DefaultEnableStateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("initiateDefaultEnableState: exp disabled, need cleanup"),
)

object OfflineSelfKeepCountFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = emptyList(),
    strings = listOf("offline_cache_self_keep_count"),
)

private fun DexKitBridge.findOfflineDaoImplMethods(): Pair<MethodData, MethodData> {
    val statementClass = findMethod {
        matcher {
            name = "createQuery"
            returnType = "java.lang.String"
            paramCount = 0
            addUsingString("SET score = 0 , has_watched = 0", StringMatchType.Contains)
        }
    }.single().declaredClassName

    val queryCandidates = findMethod {
        matcher {
            returnType = "java.util.List"
            paramTypes(listOf("int", "long", "long", "java.lang.String"))
        }
    }.filter { (it.accessFlags and APP_AB_NON_CONCRETE_MASK) == 0 }

    val matches = queryCandidates.mapNotNull { queryMethod ->
        val resetMethod = findMethod {
            matcher {
                declaredClass(queryMethod.declaredClassName)
                returnType = "void"
                paramCount = 0
            }
        }.singleOrNull { method ->
            (method.accessFlags and APP_AB_NON_CONCRETE_MASK) == 0 &&
                method.instructions.any { ins ->
                    ins.opcodeEnum == Opcode.IGET_OBJECT && ins.fieldRef?.className == statementClass
                }
        }
        resetMethod?.let { it to queryMethod }
    }
    return matches.single()
}

val offlineResetWatchedMethod = findMethodDirect {
    findOfflineDaoImplMethods().first
}

val offlineUnwatchedQueryMethod = findMethodDirect {
    findOfflineDaoImplMethods().second
}
