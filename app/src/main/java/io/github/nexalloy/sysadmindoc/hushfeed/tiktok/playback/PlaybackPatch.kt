package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.playback

import android.os.Build
import io.github.nexalloy.callMethodOrNull
import io.github.nexalloy.invokeOriginalMethod
import io.github.nexalloy.patch
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

val ShowSeekbar = patch(
    name = "Show progress bar",
    description = "Always shows the video progress bar on feed videos where TikTok hides it (HushFeed).",
) {
    runCatching {
        ShouldShowProgressBarFingerprint.hookMethod {
            before { param ->
                if (param.args.firstOrNull() != null) {
                    param.result = true
                }
            }
        }
    }
    runCatching {
        ::setSeekBarShowTypeMethod.hookMethod {
            before { param ->
                val lastIdx = param.args.lastIndex
                if (lastIdx >= 0) {
                    val type = param.args[lastIdx] as? Int ?: return@before
                    if (type == 3 || type == 4) {
                        param.args[lastIdx] = 0
                    }
                }
            }
        }
    }
}

val StopVideoLooping = patch(
    name = "Stop video looping",
    description = "Stops videos at the end instead of looping automatically (HushFeed).",
    use = false,
) {
    runCatching {
        VideoEngineSetLoopingFingerprint.hookMethod {
            before { param ->
                param.args[0] = false
            }
        }
    }
}

val PlayOriginalAudio = patch(
    name = "Play original audio",
    description = "Disables TikTok AI auto-dubbing tracks, dubbed video copies, and automatic dubbed audio stream switching (HushFeed).",
    use = false,
) {
    runCatching {
        AudioGetTtsInfosFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }
    runCatching {
        AwemeGetTranslatedVideoFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }
    runCatching {
        AudioLanguageSwitchFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }
}

private object SdrPlaybackHelper {
    private fun isHdrGear(gear: Any?): Boolean {
        if (gear == null) return false
        val type = gear.callMethodOrNull("getHdrType")
        if (type is Int) return type != 0
        return gear.callMethodOrNull("isHdr") == true
    }

    fun dropHdrGears(original: List<*>?): List<*>? {
        if (original == null || original.size < 2) return original
        val sdr = original.filter { !isHdrGear(it) }
        return if (sdr.isNotEmpty() && sdr.size < original.size) sdr else original
    }

    private fun hdrType(variant: Any?): Long {
        val value = when (variant) {
            is JSONObject -> variant.opt("hdr_type")
            is Map<*, *> -> variant["hdr_type"]
            else -> null
        }
        return when (value) {
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    private fun sdrVariants(variants: List<*>?): List<Any?>? {
        if (variants == null || variants.size < 2) return null
        val sdr = variants.filter { hdrType(it) == 0L }
        return if (sdr.isNotEmpty() && sdr.size < variants.size) sdr else null
    }

    fun filterModelMap(original: Map<*, *>?): Map<*, *>? {
        if (original == null) return null
        val raw = original["dynamic_video"] as? Map<*, *> ?: return original
        val list = raw["dynamic_video_list"] as? List<*> ?: return original
        val sdr = sdrVariants(list) ?: return original
        val dynamic = LinkedHashMap<Any?, Any?>(raw).apply { put("dynamic_video_list", sdr) }
        return LinkedHashMap<Any?, Any?>(original).apply { put("dynamic_video", dynamic) }
    }

    fun filterModelJson(original: String?): String? {
        if (original == null || !original.contains("hdr_type")) return original
        return runCatching {
            val root = JSONObject(original)
            val dynamic = root.optJSONObject("dynamic_video") ?: return original
            val values = dynamic.optJSONArray("dynamic_video_list") ?: return original
            val variants = List(values.length()) { values.get(it) }
            val sdr = sdrVariants(variants) ?: return original
            val kept = JSONArray()
            sdr.forEach { kept.put(it) }
            dynamic.put("dynamic_video_list", kept)
            root.toString()
        }.getOrDefault(original)
    }
}

private const val SURFACE_VIEW_GATE = "player_enable_surface_surfaceview"
private const val SEARCH_SURFACE_VIEW_GATE = "search_player_surface_view"

val PlaySdr = patch(
    name = "Play SDR instead of HDR",
    description = "Filters HDR video gears and forces TextureView on Android 13+ so unmarked Dolby Vision/HDR10+ streams tone map to SDR (HushFeed).",
    use = false,
) {
    // On Android 13+, answer TikTok's two App AB surface-view gates for a TextureView so HWUI
    // tone-maps unmarked HDR (Dolby Vision / HDR10+) into the window's SDR range (HushFeed df7934b).
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching {
            ::appAbIntGetterMethods.dexMethodList.forEach { method ->
                runCatching {
                    method.hookMethod {
                        after { param ->
                            val key = param.args.getOrNull(2) as? String ?: return@after
                            when (key) {
                                SURFACE_VIEW_GATE -> {
                                    if (param.result != 0) param.result = 0
                                }
                                SEARCH_SURFACE_VIEW_GATE -> {
                                    val value = param.result as? Int ?: return@after
                                    val answer = value and 1.inv()
                                    if (answer != value) param.result = answer
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    runCatching {
        PlayerConfigForceHdrOffFingerprint.hookMethod {
            before { param ->
                param.result = true
            }
        }
    }
    listOf(
        SimVideoSetBitRateFingerprint,
        SimVideoUrlModelSetBitRateFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    val list = param.args.getOrNull(0) as? List<*> ?: return@before
                    param.args[0] = SdrPlaybackHelper.dropHdrGears(list)
                }
            }
        }
    }
    listOf(
        SimVideoUrlModelSetDashVideoModelMapFingerprint,
        SimVideoSetVideoModelMapFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    val map = param.args.getOrNull(0) as? Map<*, *> ?: return@before
                    param.args[0] = SdrPlaybackHelper.filterModelMap(map)
                }
            }
        }
    }
    listOf(
        SimVideoUrlModelSetDashVideoModelStrFingerprint,
        SimVideoSetVideoModelStrFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    val json = param.args.getOrNull(0) as? String ?: return@before
                    param.args[0] = SdrPlaybackHelper.filterModelJson(json)
                }
            }
        }
    }
}

val KeepOfflineVideos = patch(
    name = "Keep offline videos",
    description = "Prevents offline video expiry/auto-cleanup and replays saved offline videos in For You when exhausted (HushFeed).",
    use = false,
) {
    val keptLifetimeMs = TimeUnit.DAYS.toMillis(3650)

    runCatching {
        OfflineVideoLifetimeFingerprint.hookMethod {
            before { param ->
                param.result = keptLifetimeMs
            }
        }
    }

    listOf(
        AutoAdjustBootFingerprint,
        AutoAdjustRollbackFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                before { param ->
                    param.result = null
                }
            }
        }
    }

    runCatching {
        DefaultEnableStateFingerprint.hookMethod {
            before { param ->
                param.result = false
            }
        }
    }

    runCatching {
        OfflineSelfKeepCountFingerprint.hookMethod {
            before { param ->
                param.result = Integer.valueOf(0)
            }
        }
    }

    val replaying = ThreadLocal<Boolean>()
    runCatching {
        val resetMethod = ::offlineResetWatchedMethod.method.apply { isAccessible = true }
        ::offlineUnwatchedQueryMethod.hookMethod {
            after { param ->
                if (replaying.get() == true) return@after
                val list = param.result as? List<*> ?: return@after
                if (list.isNotEmpty()) return@after
                replaying.set(true)
                try {
                    resetMethod.invoke(param.thisObject)
                    param.result = param.invokeOriginalMethod()
                } finally {
                    replaying.remove()
                }
            }
        }
    }
}
