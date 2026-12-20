package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController

object Prefs {
    private const val PREFS_NAME = "cleanlink_prefs"
    private const val KEY_AUTO_CLEAN_ON_OPEN = "auto_clean_on_open"

    fun isAutoCleanOnOpen(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CLEAN_ON_OPEN, false)
    }

    fun setAutoCleanOnOpen(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CLEAN_ON_OPEN, enabled)
            .apply()
    }
}

object ClipboardHelper {
    fun readText(context: Context): String? {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
        if (!clipboard.hasPrimaryClip()) return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    fun writeText(context: Context, text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Clean link", text))
    }
}

object UiUtils {
    @Suppress("DEPRECATION")
    fun setupEdgeToEdge(activity: Activity, rootView: View, cardView: View? = null) {
        val window = activity.window
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.setSystemBarsAppearance(
                0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        } else {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }

        rootView.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
            }
            insets
        }
        rootView.requestApplyInsets()

        if (cardView != null) {
            val maxPx = (600f * activity.resources.displayMetrics.density).toInt()
            val parent = cardView.parent as? View ?: return
            parent.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val available = v.width - v.paddingLeft - v.paddingRight
                if (available <= 0) return@addOnLayoutChangeListener
                val targetWidth = if (available > maxPx) maxPx else ViewGroup.LayoutParams.MATCH_PARENT
                val lp = cardView.layoutParams
                if (lp.width != targetWidth) {
                    lp.width = targetWidth
                    cardView.layoutParams = lp
                }
            }
        }
    }
}
