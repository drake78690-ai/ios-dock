package com.example.iosdock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView
import android.widget.LinearLayout

class DockAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var dockView: LinearLayout? = null
    private var isDockVisible = false
    private val launcherPackages = mutableSetOf<String>()

    companion object {
        var instance: DockAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        loadLauncherPackages()
        buildOrUpdateDock()
    }

    private fun loadLauncherPackages() {
        launcherPackages.clear()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfos = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        for (info in resolveInfos) {
            launcherPackages.add(info.activityInfo.packageName)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (!DockPrefs.getEnabled(this)) {
            hideDock()
            return
        }

        // Ignore system UI overlays like volume bar
        if (pkg == "com.android.systemui") return

        if (launcherPackages.contains(pkg)) {
            showDock()
        } else {
            hideDock()
        }
    }

    fun buildOrUpdateDock() {
        val wm = windowManager ?: return
        if (!DockPrefs.getEnabled(this)) {
            hideDock()
            return
        }

        val widthPx = dp(DockPrefs.getWidth(this))
        val heightPx = dp(DockPrefs.getHeight(this))
        val radiusPx = dp(DockPrefs.getRadius(this)).toFloat()
        val iconPx = dp(DockPrefs.getIconSize(this))
        val posXPx = dp(DockPrefs.getPosX(this))
        val posYPx = dp(DockPrefs.getPosY(this))
        val alpha = (DockPrefs.getOpacity(this) * 2.55f).toInt().coerceIn(20, 255)
        val isDark = DockPrefs.isDarkGlass(this)

        if (dockView == null) {
            dockView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
        }

        val container = dockView!!
        container.removeAllViews()

        val bgColor = if (isDark) Color.argb(alpha, 28, 28, 30) else Color.argb(alpha, 245, 245, 247)
        val borderColor = if (isDark) Color.argb(60, 255, 255, 255) else Color.argb(120, 255, 255, 255)
        container.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(bgColor)
            setStroke(dp(1), borderColor)
        }

        for (slot in 0..3) {
            val pkg = DockPrefs.getAppPackage(this, slot)
            val iv = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply {
                    weight = 1f
                    gravity = Gravity.CENTER
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
                if (pkg != null) {
                    try {
                        setImageDrawable(packageManager.getApplicationIcon(pkg))
                    } catch (e: Exception) {
                        setImageResource(android.R.drawable.sym_def_app_icon)
                    }
                    setOnClickListener {
                        animate().scaleX(0.85f).scaleY(0.85f).setDuration(80).withEndAction {
                            animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                            val launch = packageManager.getLaunchIntentForPackage(pkg)
                            launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            if (launch != null) startActivity(launch)
                        }.start()
                    }
                } else {
                    setImageResource(android.R.drawable.ic_input_add)
                    this.alpha = 150 / 255f
                }
            }
            container.addView(iv)
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0)

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = posXPx
            y = posYPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = 40
            }
        }

        if (isDockVisible) {
            wm.updateViewLayout(container, params)
        } else {
            wm.addView(container, params)
            isDockVisible = true
        }
    }

    private fun showDock() {
        if (!isDockVisible) buildOrUpdateDock()
        dockView?.visibility = View.VISIBLE
    }

    private fun hideDock() {
        dockView?.visibility = View.GONE
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        if (isDockVisible && dockView != null) {
            windowManager?.removeView(dockView)
        }
    }
}
