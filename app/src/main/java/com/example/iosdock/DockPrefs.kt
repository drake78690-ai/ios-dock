package com.example.iosdock

import android.content.Context
import android.content.SharedPreferences

object DockPrefs {
    private const val PREF_NAME = "ios_dock_prefs"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getEnabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean("enabled", v).apply()

    fun getWidth(c: Context) = prefs(c).getInt("width", 340) // in dp
    fun setWidth(c: Context, v: Int) = prefs(c).edit().putInt("width", v).apply()

    fun getHeight(c: Context) = prefs(c).getInt("height", 82) // in dp
    fun setHeight(c: Context, v: Int) = prefs(c).edit().putInt("height", v).apply()

    fun getPosY(c: Context) = prefs(c).getInt("pos_y", 28) // distance from bottom (dp)
    fun setPosY(c: Context, v: Int) = prefs(c).edit().putInt("pos_y", v).apply()

    fun getPosX(c: Context) = prefs(c).getInt("pos_x", 0) // horizontal offset (dp)
    fun setPosX(c: Context, v: Int) = prefs(c).edit().putInt("pos_x", v).apply()

    fun getRadius(c: Context) = prefs(c).getInt("radius", 30) // corner radius (dp)
    fun setRadius(c: Context, v: Int) = prefs(c).edit().putInt("radius", v).apply()

    fun getIconSize(c: Context) = prefs(c).getInt("icon_size", 54) // in dp
    fun setIconSize(c: Context, v: Int) = prefs(c).edit().putInt("icon_size", v).apply()

    fun getOpacity(c: Context) = prefs(c).getInt("opacity", 55) // 10..100 %
    fun setOpacity(c: Context, v: Int) = prefs(c).edit().putInt("opacity", v).apply()

    fun isDarkGlass(c: Context) = prefs(c).getBoolean("dark_glass", false)
    fun setDarkGlass(c: Context, v: Boolean) = prefs(c).edit().putBoolean("dark_glass", v).apply()

    fun getAppPackage(c: Context, slot: Int): String? =
        prefs(c).getString("app_$slot", null)

    fun setAppPackage(c: Context, slot: Int, pkg: String) =
        prefs(c).edit().putString("app_$slot", pkg).apply()

    fun resetDefaults(c: Context) {
        prefs(c).edit()
            .putInt("width", 340)
            .putInt("height", 82)
            .putInt("pos_y", 28)
            .putInt("pos_x", 0)
            .putInt("radius", 30)
            .putInt("icon_size", 54)
            .putInt("opacity", 55)
            .putBoolean("dark_glass", false)
            .apply()
    }
}
