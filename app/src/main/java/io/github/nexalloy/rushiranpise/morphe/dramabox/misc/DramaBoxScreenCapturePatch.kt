package io.github.nexalloy.rushiranpise.morphe.dramabox.misc

import android.view.Window
import android.view.WindowManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import io.github.nexalloy.patch

val AllowScreenCapture = patch(
    name = "Allow screenshots & screen recording",
    description = "Clears FLAG_SECURE on DramaBox windows so screenshots and screen recording are not blocked.",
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
}
