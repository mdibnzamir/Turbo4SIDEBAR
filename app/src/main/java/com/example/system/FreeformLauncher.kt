package com.example.system

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import com.example.model.LaunchBehavior
import com.example.service.TurboSideAccessibilityService

object FreeformLauncher {

    private const val WINDOWING_MODE_FREEFORM = 5

    enum class LaunchResult {
        LAUNCHED_FREEFORM,
        LAUNCHED_SPLIT_SCREEN,
        LAUNCHED_STANDARD_NEEDS_SETUP,
        LAUNCHED_STANDARD,
        APP_NOT_FOUND
    }

    fun isFreeformSupportEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
    }

    fun launchApp(
        context: Context,
        packageName: String,
        behavior: LaunchBehavior
    ): LaunchResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return LaunchResult.APP_NOT_FOUND

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (behavior == LaunchBehavior.STANDARD) {
            return runCatching {
                context.startActivity(launchIntent)
                LaunchResult.LAUNCHED_STANDARD
            }.getOrDefault(LaunchResult.APP_NOT_FOUND)
        }

        val freeformEnabledInRom = isFreeformSupportEnabled(context)
        val splitHelperActive = TurboSideAccessibilityService.isConnected.value

        // If user specifically chose Split Screen, or Freeform is off on ROM and Split Helper is active:
        if (behavior == LaunchBehavior.SPLIT_SCREEN || (!freeformEnabledInRom && splitHelperActive)) {
            if (splitHelperActive && TurboSideAccessibilityService.triggerSplitScreen()) {
                val adjacentIntent = Intent(launchIntent).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                            Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                    )
                }
                val options = buildMultiWindowOptions(context, computeSplitBounds(context), requestFreeform = false)
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching {
                        if (options != null) {
                            context.startActivity(adjacentIntent, options.toBundle())
                        } else {
                            context.startActivity(adjacentIntent)
                        }
                    }.onFailure {
                        runCatching { context.startActivity(launchIntent) }
                    }
                }, 300L)
                return LaunchResult.LAUNCHED_SPLIT_SCREEN
            }
        }

        // Try Freeform compact floating window bounds + WINDOWING_MODE_FREEFORM
        val multiWindowIntent = Intent(launchIntent).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
        }

        val launchedWithBounds = runCatching {
            val bounds = computeFloatingBounds(context)
            val options = buildMultiWindowOptions(context, bounds, requestFreeform = true)
            if (options != null) {
                context.startActivity(multiWindowIntent, options.toBundle())
            } else {
                context.startActivity(multiWindowIntent)
            }
            true
        }.getOrDefault(false)

        if (launchedWithBounds) {
            return if (freeformEnabledInRom) {
                LaunchResult.LAUNCHED_FREEFORM
            } else {
                LaunchResult.LAUNCHED_STANDARD_NEEDS_SETUP
            }
        }

        return runCatching {
            context.startActivity(launchIntent)
            if (freeformEnabledInRom) LaunchResult.LAUNCHED_STANDARD else LaunchResult.LAUNCHED_STANDARD_NEEDS_SETUP
        }.getOrDefault(LaunchResult.APP_NOT_FOUND)
    }

    private fun buildMultiWindowOptions(
        context: Context,
        bounds: Rect,
        requestFreeform: Boolean
    ): ActivityOptions? {
        return runCatching {
            val options = ActivityOptions.makeBasic()
            options.setLaunchBounds(bounds)
            if (requestFreeform) {
                runCatching {
                    val method = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType
                    )
                    method.invoke(options, WINDOWING_MODE_FREEFORM)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    options.setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }
            }
            options
        }.getOrNull()
    }

    private fun screenDimensions(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = context.resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun computeFloatingBounds(context: Context): Rect {
        val (screenW, screenH) = screenDimensions(context)
        val winW = (screenW * 0.68f).toInt().coerceAtLeast(440)
        val winH = (screenH * 0.50f).toInt().coerceAtLeast(560)
        val left = ((screenW - winW) / 2).coerceAtLeast(24)
        val top = ((screenH - winH) / 2).coerceAtLeast(80)
        return Rect(left, top, left + winW, top + winH)
    }

    private fun computeSplitBounds(context: Context): Rect {
        val (screenW, screenH) = screenDimensions(context)
        return Rect(0, screenH / 2, screenW, screenH)
    }
}
