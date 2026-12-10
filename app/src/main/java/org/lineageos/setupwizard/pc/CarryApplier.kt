/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

import android.content.Context
import android.util.Log
import java.io.File
import org.lineageos.setupwizard.pc.backend.AppearanceBackend
import org.lineageos.setupwizard.pc.backend.KeyboardBackend
import org.lineageos.setupwizard.pc.backend.LanguageBackend
import org.lineageos.setupwizard.pc.backend.TimeBackend

/**
 * Applies the settings the installer carried over from the live session and deletes the file, so
 * the setup starts with them in place. Wi-Fi networks need no code: the installer copies the saved
 * networks and the pages only show them as known.
 */
object CarryApplier {

    private const val TAG = "CarryApplier"

    private const val PREFS = "pc_carry"
    private const val KEY_APPLIED = "applied"

    /**
     * The settings carried over, for the pages' "Kept from your live session" chips: from the file
     * when it is still there, else from the copy kept when it was applied (the boot receiver may
     * have applied it first). Never throws.
     */
    fun findCarried(context: Context): CarriedSettings? =
        applyAndDelete(context) ?: readApplied(context)

    private fun readApplied(context: Context): CarriedSettings? =
        runCatching { prefs(context).getString(KEY_APPLIED, null)?.let(CarriedSettings::parse) }.getOrNull()

    // Device protected storage: the boot receiver runs before the person's storage is unlocked.
    private fun prefs(context: Context) =
        context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The settings that were applied, or null when there was nothing to carry. Never throws. */
    fun applyAndDelete(context: Context, file: File = File(CarriedSettings.FILE)): CarriedSettings? {
        val text = runCatching { file.takeIf { it.isFile }?.readText(Charsets.UTF_8) }.getOrNull()
        val carried = text?.let(CarriedSettings::parse)?.takeUnless { it.isEmpty }
        carried?.let {
            steps(context, it).forEach(::run)
            run { prefs(context).edit().putString(KEY_APPLIED, text).apply() }
        }
        runCatching { file.delete() }
        return carried
    }

    private fun run(step: () -> Unit) {
        runCatching(step).onFailure { Log.w(TAG, "A carried setting was not applied", it) }
    }

    private fun steps(context: Context, carried: CarriedSettings): List<() -> Unit> =
        listOf(
            { carried.timeZone?.let { TimeBackend.saveTimeZone(context, it) } },
            { carried.is24Hour?.let { TimeBackend.save24Hour(context, it) } },
            { LanguageBackend.saveLanguages(carried.localeTags) },
            { KeyboardBackend.saveFirstKnownLayout(context, carried.keyboardLayouts) },
            { carried.nightMode?.let { AppearanceBackend.saveNightMode(context, it) } },
        )
}
