package com.custom.originos.hidedock

import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class MainHook : IXposedHookLoadPackage {

    // Отступ от нижнего края в пикселях (0 = вплотную к краю, 40-60 = оставить место под полосу жестов)
    private val targetBottomPadding = 24

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.bbk.launcher2") return

        // 1. Скрываем док и убираем нижний margin у рабочей области при прикреплении к окну
        XposedHelpers.findAndHookMethod(
            View::class.java,
            "onAttachedToWindow",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as View
                    when {
                        isDockView(view) -> hideDock(view)
                        isWorkspaceView(view) -> expandWorkspaceBottom(view)
                    }
                }
            }
        )

        // 2. Блокируем возврат видимости дока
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

        // 3. Перехватываем установку нижнего отступа (paddingBottom) у сетки рабочего стола
        XposedHelpers.findAndHookMethod(
            View::class.java,
            "setPadding",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as View
                    if (isWorkspaceView(view)) {
                        val bottom = param.args[3] as Int
                        if (bottom > targetBottomPadding) {
                            param.args[3] = targetBottomPadding
                        }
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
        return checkResourceName(view) { it == "hotseat" || it.contains("dock_bar") || it == "dock" }
    }

    private fun isWorkspaceView(view: View): Boolean {
        val className = view.javaClass.simpleName.lowercase()
        if (className.contains("workspace")) {
            return true
        }
        return checkResourceName(view) { it == "workspace" }
    }

    private fun checkResourceName(view: View, matcher: (String) -> Boolean): Boolean {
        if (view.id == View.NO_ID) return false
        return try {
            val resName = view.resources.getResourceEntryName(view.id).lowercase()
            matcher(resName)
        } catch (_: Exception) {
            false
        }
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
        XposedBridge.log("OriginOS Hide Dock: скрыт док ${view.javaClass.name}")
    }

    private fun expandWorkspaceBottom(view: View) {
        if (view.paddingBottom > targetBottomPadding) {
            view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, targetBottomPadding)
        }
        val params = view.layoutParams
        if (params is ViewGroup.MarginLayoutParams && params.bottomMargin > targetBottomPadding) {
            params.bottomMargin = targetBottomPadding
            view.layoutParams = params
        }
        XposedBridge.log("OriginOS Hide Dock: расширен Workspace ${view.javaClass.name}")
    }
}
