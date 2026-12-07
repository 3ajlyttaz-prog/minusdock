package com.custom.originos.hidedock

import android.view.View
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.bbk.launcher2") return

        XposedHelpers.findAndHookMethod(
            View::class.java,
            "onAttachedToWindow",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as View
                    if (isDockView(view)) {
                        hideDock(view)
                    }
                }
            }
        )

        XposedHelpers.findAndHookMethod(
            View::class.java,
            "setVisibility",
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as View
                    val visibility = param.args[0] as Int
                    if (visibility != View.GONE && isDockView(view)) {
                        param.args[0] = View.GONE
                    }
                }
            }
        )
    }

    private fun isDockView(view: View): Boolean {
        val className = view.javaClass.simpleName.lowercase()
        if (className.contains("hotseat") || className.contains("dock")) {
            return true
        }

        if (view.id != View.NO_ID) {
            try {
                val resName = view.resources.getResourceEntryName(view.id).lowercase()
                if (resName == "hotseat" || resName.contains("dock_bar") || resName == "dock") {
                    return true
                }
            } catch (_: Exception) {
            }
        }
        return false
    }

    private fun hideDock(view: View) {
        view.visibility = View.GONE
        view.alpha = 0f
        view.layoutParams?.let { params ->
            if (params.height != 0) {
                params.height = 0
                view.layoutParams = params
            }
        }
        XposedBridge.log("OriginOS Hide Dock: скрыт элемент ${view.javaClass.name}")
    }
}
