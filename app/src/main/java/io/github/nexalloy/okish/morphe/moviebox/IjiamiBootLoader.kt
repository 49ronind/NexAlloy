package io.github.nexalloy.okish.morphe.moviebox

import android.content.pm.ApplicationInfo
import android.os.Process
import android.util.Log
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal object IjiamiBootLoader {
    private const val TAG = "NexAlloy/Ijiami"
    private const val MOVIEBOX_PACKAGE = "com.community.oneroom"
    private val loaded = AtomicBoolean(false)

    fun maybeLoad(stage: String, processOrPackage: String?, moduleInfo: ApplicationInfo?) {
        if (processOrPackage.isNullOrEmpty()) return
        if (processOrPackage != MOVIEBOX_PACKAGE && !processOrPackage.startsWith("$MOVIEBOX_PACKAGE:")) {
            return
        }
        if (!loaded.compareAndSet(false, true)) return

        val is64 = Process.is64Bit()
        val abi = if (is64) "arm64-v8a" else "armeabi-v7a"
        val libName = if (is64) "hxpatch-2d62d8b7" else "hxpatch-ed71312c"
        val soFileName = "lib$libName.so"

        Log.i(TAG, "[$stage] Arming $soFileName for $processOrPackage (abi=$abi)")

        val attempts = buildList {
            add("loadLibrary($libName)" to { System.loadLibrary(libName) })
            val nativeDir = moduleInfo?.nativeLibraryDir
            if (!nativeDir.isNullOrEmpty()) {
                val extractedPath = "$nativeDir/$soFileName"
                if (File(extractedPath).isFile) {
                    add("load($extractedPath)" to { System.load(extractedPath) })
                }
            }
            val apkPath = moduleInfo?.sourceDir
            if (!apkPath.isNullOrEmpty()) {
                val zipPath = "$apkPath!/lib/$abi/$soFileName"
                add("load($zipPath)" to { System.load(zipPath) })
            }
        }

        for ((label, loader) in attempts) {
            val result = runCatching { loader() }
            if (result.isSuccess) {
                Log.i(TAG, "[$stage] Loaded $soFileName via $label")
                return
            }
            Log.w(TAG, "[$stage] Attempt $label failed: ${result.exceptionOrNull()?.message}")
        }

        loaded.set(false)
        Log.e(TAG, "[$stage] All attempts failed to load $soFileName")
    }
}
