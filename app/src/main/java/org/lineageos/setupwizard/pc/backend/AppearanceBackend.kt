/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.app.UiModeManager
import android.content.Context
import android.provider.Settings
import org.json.JSONObject

/** One accent choice: the seed color Wallpaper & style would apply as a preset. */
data class AccentChoice(val index: Int, val seed: Int)

/**
 * Light, dark or automatic, and the accent color. The mode goes through UiModeManager as the
 * classic wizard's theme page does; the accent is the preset Wallpaper & style (ThemePicker)
 * stores in Settings.Secure theme_customization_overlay_packages, which SystemUI applies.
 */
object AppearanceBackend {

    private const val OVERLAY_ACCENT = "android.theme.customization.accent_color"
    private const val OVERLAY_PALETTE = "android.theme.customization.system_palette"
    private const val OVERLAY_SOURCE = "android.theme.customization.color_source"
    private const val OVERLAY_INDEX = "android.theme.customization.color_index"
    private const val OVERLAY_STYLE = "android.theme.customization.theme_style"
    private const val SOURCE_PRESET = "preset"
    private const val SOURCE_WALLPAPER = "home_wallpaper"
    private const val STYLE_TONAL_SPOT = "TONAL_SPOT"

    val ACCENTS =
        listOf(
            AccentChoice(1, 0xFF167C80.toInt()),
            AccentChoice(2, 0xFF1A73E8.toInt()),
            AccentChoice(3, 0xFF7B1FA2.toInt()),
            AccentChoice(4, 0xFFC2185B.toInt()),
            AccentChoice(5, 0xFFE65100.toInt()),
            AccentChoice(6, 0xFF2E7D32.toInt()),
        )

    fun readNightMode(context: Context): Int =
        context.getSystemService(UiModeManager::class.java).nightMode

    fun saveNightMode(context: Context, mode: Int) {
        context.getSystemService(UiModeManager::class.java).setNightMode(mode)
    }

    /** The accent chosen earlier, or null when the colors follow the wallpaper. */
    fun readAccent(context: Context): AccentChoice? {
        val json = readOverlays(context)
        val index = json.optString(OVERLAY_INDEX).toIntOrNull()
        return ACCENTS.firstOrNull { json.optString(OVERLAY_SOURCE) == SOURCE_PRESET && it.index == index }
    }

    fun saveAccent(context: Context, accent: AccentChoice?) {
        val json = readOverlays(context)
        accent?.let { putPreset(json, it) } ?: putWallpaper(json)
        Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
            json.toString(),
        )
    }

    private fun readOverlays(context: Context): JSONObject =
        runCatching {
                JSONObject(
                    Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                    ) ?: "{}"
                )
            }
            .getOrDefault(JSONObject())

    private fun putPreset(json: JSONObject, accent: AccentChoice) {
        val color = String.format("%08x", accent.seed)
        json.put(OVERLAY_ACCENT, color)
        json.put(OVERLAY_PALETTE, color)
        json.put(OVERLAY_SOURCE, SOURCE_PRESET)
        json.put(OVERLAY_INDEX, accent.index.toString())
        json.put(OVERLAY_STYLE, STYLE_TONAL_SPOT)
    }

    private fun putWallpaper(json: JSONObject) {
        listOf(OVERLAY_ACCENT, OVERLAY_PALETTE, OVERLAY_INDEX).forEach(json::remove)
        json.put(OVERLAY_SOURCE, SOURCE_WALLPAPER)
    }
}
