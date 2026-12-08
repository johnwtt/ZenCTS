package com.parallelc.micts.hooker

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.InputEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import com.parallelc.micts.config.XposedConfig.CONFIG_NAME
import com.parallelc.micts.config.XposedConfig.DEFAULT_CONFIG
import com.parallelc.micts.config.XposedConfig.KEY_GESTURE_TRIGGER
import com.parallelc.micts.config.XposedConfig.KEY_VIBRATE
import com.parallelc.micts.module
import com.parallelc.micts.ui.activity.triggerCircleToSearch
import io.github.libxposed.api.XposedInterface.Chain
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.lang.ref.WeakReference
import kotlin.math.abs

class AsusTouchHooker {
    companion object {
        fun hook(param: PackageReadyParam) {
            val tisClass = param.classLoader.loadClass("com.android.quickstep.TouchInteractionService")
            module!!.hook(
                tisClass.getDeclaredMethod("onInputEvent", InputEvent::class.java)
            ).intercept(OnInputEventHooker())
            module!!.log(Log.INFO, "MiCTS", "AsusTouchHooker hooked TouchInteractionService.onInputEvent")
        }

        class OnInputEventHooker : Hooker {
            private val handler = Handler(Looper.getMainLooper())
            private var serviceRef: WeakReference<Context>? = null
            private var initX = 0f
            private var initY = 0f
            private var tracking = false

            private val checkLongPress = Runnable {
                tracking = false
                val prefs = module!!.getRemotePreferences(CONFIG_NAME)
                val enabled = prefs.getBoolean(KEY_GESTURE_TRIGGER, true)
                module!!.log(Log.INFO, "MiCTS", "AsusTouchHooker longPress fired enabled=$enabled")
                if (enabled) {
                    val ok = triggerCircleToSearch(
                        1,
                        serviceRef?.get(),
                        prefs.getBoolean(KEY_VIBRATE, DEFAULT_CONFIG[KEY_VIBRATE] as Boolean)
                    )
                    module!!.log(Log.INFO, "MiCTS", "AsusTouchHooker triggerCircleToSearch=$ok")
                }
            }

            override fun intercept(chain: Chain): Any? {
                val event = chain.args[0] as? MotionEvent
                val ctx = chain.thisObject as? Context
                if (event != null && ctx != null) {
                    runCatching {
                        val prefs = module!!.getRemotePreferences(CONFIG_NAME)
                        if (prefs.getBoolean(KEY_GESTURE_TRIGGER, true)) {
                            val wm = ctx.getSystemService(WindowManager::class.java)
                            val bounds = wm.maximumWindowMetrics.bounds
                            val w = bounds.width().toFloat()
                            val h = bounds.height().toFloat()
                            val density = ctx.resources.displayMetrics.density
                            val x = event.rawX
                            val y = event.rawY
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    if (y >= h * 0.88f) {
                                        module!!.log(Log.INFO, "MiCTS", "AsusTouchHooker DOWN x=$x y=$y w=$w h=$h d=$density")
                                    }
                                    if (y >= h - 56f * density && x >= w * 0.22f && x <= w * 0.78f) {
                                        serviceRef = WeakReference(ctx)
                                        initX = x
                                        initY = y
                                        tracking = true
                                        handler.removeCallbacks(checkLongPress)
                                        handler.postDelayed(checkLongPress, ViewConfiguration.getLongPressTimeout().toLong())
                                    }
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    if (tracking && (abs(x - initX) > 16f * density || abs(y - initY) > 16f * density)) {
                                        tracking = false
                                        handler.removeCallbacks(checkLongPress)
                                    }
                                }
                                MotionEvent.ACTION_UP,
                                MotionEvent.ACTION_CANCEL,
                                MotionEvent.ACTION_POINTER_DOWN -> {
                                    if (tracking) {
                                        tracking = false
                                        handler.removeCallbacks(checkLongPress)
                                    }
                                }
                            }
                        }
                    }.onFailure { e ->
                        module!!.log(Log.ERROR, "MiCTS", "AsusTouchHooker fail", e)
                    }
                }
                return chain.proceed()
            }
        }
    }
}
