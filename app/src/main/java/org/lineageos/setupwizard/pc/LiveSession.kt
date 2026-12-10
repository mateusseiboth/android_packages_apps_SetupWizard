/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import java.io.File
import org.lineageos.setupwizard.util.SetupWizardUtils
import org.lineageos.setupwizard.wizardmanager.WizardManager

/**
 * The live session (the live ISO, kernel command line `pc.live=1`, user data in RAM or on the
 * stick) never shows the setup: it starts on the desktop with the build's defaults. The data is
 * RAM, so this runs on every live boot, from the application start and from the boot broadcasts.
 */
object LiveSession {

    private const val TAG = "LiveSession"
    private const val CMDLINE = "/proc/cmdline"
    private const val LIVE_ARGUMENT = "pc.live=1"
    private const val GMS_SETUP_PACKAGE = "com.google.android.setupwizard"

    fun isLive(cmdline: String = readCmdline()): Boolean =
        cmdline.split(' ', '\n').contains(LIVE_ARGUMENT)

    private fun readCmdline(): String =
        runCatching { File(CMDLINE).readText() }.getOrDefault("")

    /**
     * Sets the flags the setup would, without showing it. The language stays the build's default
     * and the time zone stays as it is. Does nothing and returns false outside a live session.
     */
    fun skipSetup(context: Context): Boolean {
        if (!isLive()) return false
        // A persistent live USB keeps the flags: its second boot has nothing left to do.
        if (SetupWizardUtils.isSetupComplete(context)) return true
        SetupWizardUtils.completeProvisioning(context)
        disableSetupComponents(context)
        showHome(context)
        Log.i(TAG, "Live session: setup skipped")
        return true
    }

    /**
     * The Google edition's own setup is a home screen of another package: it is turned off the way
     * it turns itself off when it ends, and an Android that already started it goes to the launcher.
     */
    private fun disableSetupComponents(context: Context) {
        runCatching {
                context.packageManager.setApplicationEnabledSetting(
                    GMS_SETUP_PACKAGE,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            .onFailure { Log.d(TAG, "No Google setup to turn off") }
        SetupWizardUtils.disableComponent(context, WizardManager::class.java)
    }

    private fun showHome(context: Context) {
        val home =
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(home) }
            .onFailure { Log.w(TAG, "Could not open the home screen", it) }
    }

    /** The receiver that runs this at boot turns itself off once the setup is over. */
    fun disableReceiver(context: Context, receiver: Class<*>) {
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, receiver),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
