package io.github.nexalloy.sysadmindoc.hushfeed.tiktok.interaction

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Window
import android.view.WindowManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.patch
import io.github.nexalloy.sysadmindoc.hushfeed.tiktok.playback.appAbBooleanGetterMethods
import java.lang.ref.WeakReference

val DisableScreenCaptureDetection = patch(
    name = "Disable screen capture detection",
    description = "Stops TikTok from detecting screenshots and screen recordings (HushFeed).",
) {
    runCatching {
        AntiRecordingAddedFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }
    runCatching {
        AntiRecordingRemovedFingerprint.hookMethod {
            before { param ->
                param.result = null
            }
        }
    }
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val stubHook = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = null
                }
            }
            XposedBridge.hookAllMethods(Activity::class.java, "registerScreenCaptureCallback", stubHook)
            XposedBridge.hookAllMethods(Activity::class.java, "unregisterScreenCaptureCallback", stubHook)
        }
    }
}

val DisableLongPressRepost = patch(
    name = "Disable long-press repost",
    description = "Consumes long-press on the Like button so it neither reposts nor triggers a like (HushFeed).",
) {
    runCatching {
        LongPressRepostGateFingerprint.hookMethod {
            before { param ->
                // Return true to consume the long-click without falling through to a tap/like.
                param.result = true
            }
        }
    }
}

val DisableLongPressQuickShare = patch(
    name = "Disable long-press quick share",
    description = "Prevents holding the Share button from opening TikTok's quick-share menu (HushFeed).",
    use = false,
) {
    runCatching {
        ::longPressQuickShareGateMethod.hookMethod {
            before { param ->
                param.result = 0
            }
        }
    }
}

private const val HOLD_FIRST_GATE = "feed_speed_up_increase_priority"

private object HoldMenuGuard {
    @Volatile
    private var openRef: WeakReference<Dialog> = WeakReference(null)

    private fun activityOf(context: Context?): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    fun shouldSkip(menu: Dialog): Boolean {
        val first = openRef.get()
        if (first != null && first !== menu && first.isShowing &&
            activityOf(first.context) === activityOf(menu.context)
        ) {
            return true
        }
        openRef = WeakReference(menu)
        return false
    }
}

val KeepHoldOffActionButtons = patch(
    name = "Keep long-press speed off action buttons",
    description = "Prevents holding Like, Comment, or Share from triggering 2x hold-speed playback and blocks duplicate held-video menus (HushFeed).",
) {
    runCatching {
        ::appAbBooleanGetterMethods.dexMethodList.forEach { method ->
            runCatching {
                method.hookMethod {
                    after { param ->
                        if (param.result == true && param.args.getOrNull(1) == HOLD_FIRST_GATE) {
                            param.result = false
                        }
                    }
                }
            }
        }
    }

    // HushFeed #675: On accounts without held-Like repost enabled, VideoDiggAssem's (FF)Z hit-test
    // starts by checking its own static ()Z gate and returns false before inspecting touch bounds.
    // Scope-force that static gate to true only while inside (FF)Z so Like still claims presses on
    // the heart without affecting the separate long-press handler.
    val likeHitTestDepth = ThreadLocal<Int>()
    runCatching {
        val hitTests = ::videoDiggHitTestMethods.dexMethodList
        val holdGates = ::videoDiggHoldGateMethods.dexMethodList
        if (hitTests.isNotEmpty() && holdGates.isNotEmpty()) {
            hitTests.forEach { method ->
                runCatching {
                    method.hookMethod {
                        before {
                            likeHitTestDepth.set((likeHitTestDepth.get() ?: 0) + 1)
                        }
                        after {
                            val next = (likeHitTestDepth.get() ?: 1) - 1
                            if (next <= 0) likeHitTestDepth.remove() else likeHitTestDepth.set(next)
                        }
                    }
                }
            }
            holdGates.forEach { method ->
                runCatching {
                    method.hookMethod {
                        before { param ->
                            if ((likeHitTestDepth.get() ?: 0) > 0) {
                                param.result = true
                            }
                        }
                    }
                }
            }
        }
    }

    // HushFeed #782/#330: Prevent duplicate held-video menus stacked on the same Activity.
    runCatching {
        ::holdMenuShowMethod.hookMethod {
            before { param ->
                val dialog = param.thisObject as? Dialog ?: return@before
                if (HoldMenuGuard.shouldSkip(dialog)) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        XposedBridge.log("NexAlloy: TikTok KeepHoldOffActionButtons skipped HoldMenu (${it.message})")
    }
}

val AllowScreenCapture = patch(
    name = "Allow screenshots and Circle to Search",
    description = "Clears FLAG_SECURE on TikTok windows and lifts Circle to Search restrictions (HushFeed).",
    use = false,
) {
    runCatching {
        val secureFlag = WindowManager.LayoutParams.FLAG_SECURE
        XposedBridge.hookAllMethods(
            Window::class.java,
            "addFlags",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val flags = param.args.getOrNull(0) as? Int ?: return
                    if ((flags and secureFlag) != 0) {
                        param.args[0] = flags and secureFlag.inv()
                    }
                }
            },
        )
        XposedBridge.hookAllMethods(
            Window::class.java,
            "setFlags",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val flags = param.args.getOrNull(0) as? Int ?: return
                    if ((flags and secureFlag) != 0) {
                        param.args[0] = flags and secureFlag.inv()
                    }
                }
            },
        )
        XposedBridge.hookAllMethods(
            Window::class.java,
            "setAttributes",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val attrs = param.args.getOrNull(0) as? WindowManager.LayoutParams ?: return
                    if ((attrs.flags and secureFlag) != 0) {
                        attrs.flags = attrs.flags and secureFlag.inv()
                    }
                }
            },
        )
    }
    runCatching {
        CircleSearchBlockFingerprint.hookMethod {
            after { param ->
                if (param.result is Boolean) {
                    param.result = false
                }
            }
        }
    }
}
