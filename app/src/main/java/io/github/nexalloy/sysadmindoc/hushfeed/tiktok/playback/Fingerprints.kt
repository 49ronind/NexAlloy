package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.playback

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findFieldDirect
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.findMethodListDirect
import io.github.nexalloy.morphe.opcodeEnum
import org.luckypray.dexkit.DexAccessFlags
import org.luckypray.dexkit.result.FieldData
import org.luckypray.dexkit.result.MethodData

object VideoEngineSetLoopingFingerprint : Fingerprint(
    definingClass = "Lcom/ss/ttvideoengine/TTVideoEngine;",
    name = "setLooping",
    returnType = "V",
    parameters = listOf("Z"),
)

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

private const val ORIGINAL_LANGUAGE_LABEL = ", mOriginalLanguageCode="

private fun resolveAudioLanguageFields(switch: MethodData): Pair<FieldData, FieldData> {
    val code = switch.instructions
    val label = code.indexOfFirst { it.string == ORIGINAL_LANGUAGE_LABEL }
    check(label >= 0) { "Audio language switch does not log $ORIGINAL_LANGUAGE_LABEL" }
    val original = code.drop(label + 1).firstNotNullOfOrNull { insn ->
        if (insn.opcodeEnum != Opcode.IGET_OBJECT) null
        else insn.fieldRef?.takeIf { it.typeName == "java.lang.String" }
    } ?: error("Audio language switch original field not found")
    val holder = code.mapNotNull { insn ->
        if (insn.opcodeEnum != Opcode.IGET_OBJECT) null
        else insn.fieldRef?.takeIf {
            it.className == switch.className && it.typeName == original.className
        }
    }.distinctBy { it.descriptor }.single()
    return holder to original
}

val audioLanguageHolderField = findFieldDirect {
    resolveAudioLanguageFields(AudioLanguageSwitchFingerprint()).first
}

val audioLanguageOriginalField = findFieldDirect {
    resolveAudioLanguageFields(AudioLanguageSwitchFingerprint()).second
}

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
