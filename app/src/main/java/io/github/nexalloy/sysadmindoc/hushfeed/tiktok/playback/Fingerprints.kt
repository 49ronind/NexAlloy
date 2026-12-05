package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.playback

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.StrictQuery
import io.github.nexalloy.morphe.fieldAccess
import io.github.nexalloy.morphe.findMethodDirect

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
