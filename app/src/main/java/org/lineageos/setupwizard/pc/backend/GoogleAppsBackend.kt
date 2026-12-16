/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.io.File
import kotlin.concurrent.thread
import org.lineageos.setupwizard.R

/**
 * What the setup and PcInstaller agree on for the Google apps add-on. Every name of the contract is
 * here; the status query goes through [STATUS_SOURCE], so moving it from the broadcast to the
 * provider call is the change of that one line.
 */
object PcInstallerContract {
    const val PACKAGE = "org.lineageos.pcinstaller"

    /** Installs an add-on: size, download, apply, "Restart now". Answers RESULT_OK, or RESULT_CANCELED with [EXTRA_ERROR]. */
    const val ACTION_INSTALL_ADDON = "org.lineageos.pcinstaller.action.INSTALL_ADDON"
    const val ACTION_ADDON_STATUS = "org.lineageos.pcinstaller.action.ADDON_STATUS"
    const val EXTRA_NAME = "name"
    const val EXTRA_ERROR = "error"

    /** The add-on's state in the Bundle of the provider call: active, pending or absent (edition: gapps, microg or none). */
    const val EXTRA_STATUS = "state"
    const val STATUS_URI = "content://org.lineageos.pcinstaller.addons"
    const val STATUS_METHOD = "status"

    /** Statuses that mean the add-on is in, or comes in at the next restart: the page is not shown. */
    val STATUSES_IN = setOf("active", "pending")

    const val ERROR_OFFLINE = "offline"
    const val ERROR_NO_ROOM = "no_room"

    const val GOOGLE_APPS = "google-apps"

    /** PcInstaller answers through its add-on provider (README "Add-ons from other apps"). */
    val STATUS_SOURCE: AddonStatusSource = ProviderStatusSource

    /** signature|privileged: the setup holds it as a privileged app. */
    const val PERMISSION_MANAGE_ADDONS = "org.lineageos.pcinstaller.permission.MANAGE_ADDONS"
}

/** How the setup asks PcInstaller for an add-on's status. [onStatus] runs on the main thread, with null when nobody answers. */
fun interface AddonStatusSource {
    fun query(context: Context, name: String, onStatus: (String?) -> Unit)
}

/** An ordered broadcast to PcInstaller; its receiver puts the status in the result extras (or the result data). */
object BroadcastStatusSource : AddonStatusSource {
    override fun query(context: Context, name: String, onStatus: (String?) -> Unit) {
        val intent =
            Intent(PcInstallerContract.ACTION_ADDON_STATUS)
                .setPackage(PcInstallerContract.PACKAGE)
                .putExtra(PcInstallerContract.EXTRA_NAME, name)
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES or Intent.FLAG_RECEIVER_FOREGROUND)
        val answer =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    onStatus(getResultExtras(false)?.getString(PcInstallerContract.EXTRA_STATUS) ?: resultData)
                }
            }
        context.sendOrderedBroadcast(intent, null, answer, null, Activity.RESULT_CANCELED, null, null)
    }
}

/** A call to PcInstaller's add-on provider, off the main thread: method "status", the add-on's name as the argument. */
object ProviderStatusSource : AddonStatusSource {
    override fun query(context: Context, name: String, onStatus: (String?) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        thread(name = "pc-addon-status") {
            val status =
                runCatching {
                        context.contentResolver
                            .call(
                                Uri.parse(PcInstallerContract.STATUS_URI),
                                PcInstallerContract.STATUS_METHOD,
                                name,
                                null,
                            )
                            ?.getString(PcInstallerContract.EXTRA_STATUS)
                    }
                    .getOrNull()
            main.post { onStatus(status) }
        }
    }
}

/** What the page says after PcInstaller comes back. */
enum class GoogleAppsOutcome(val message: Int) {
    INSTALLED(R.string.pc_google_installed),
    OFFLINE(R.string.pc_google_error_offline),
    NO_ROOM(R.string.pc_google_error_no_room),
    FAILED(R.string.pc_google_error_other),
}

/**
 * The Google apps page: offered on the microG edition while the google-apps add-on is not in, and
 * only when PcInstaller can install it.
 */
object GoogleAppsBackend {

    private const val SYSTEM_ROOT = "/system"

    /**
     * The edition marks pc-installd and PcInstaller read (installd source.c FLAVOR_MARKS, core
     * Updates.EDITION_MARKS), in their order: the first folder found decides. The add-on's own
     * folder comes first, so a system that already has the add-on is not offered it. microG's
     * GmsCore and Google's have the same package name, so the packages cannot tell the editions apart.
     */
    private val EDITION_MARKS =
        listOf(
            "product/etc/pc-addons/google-apps" to false,
            "product/priv-app/Phonesky" to false,
            "system_ext/priv-app/Phonesky" to false,
            "priv-app/Phonesky" to false,
            "product/priv-app/GmsCore" to true,
            "system_ext/priv-app/GmsCore" to true,
            "priv-app/GmsCore" to true,
        )

    private val ERRORS =
        mapOf(
            PcInstallerContract.ERROR_OFFLINE to GoogleAppsOutcome.OFFLINE,
            PcInstallerContract.ERROR_NO_ROOM to GoogleAppsOutcome.NO_ROOM,
        )

    fun installIntent(): Intent =
        Intent(PcInstallerContract.ACTION_INSTALL_ADDON)
            .setPackage(PcInstallerContract.PACKAGE)
            .putExtra(PcInstallerContract.EXTRA_NAME, PcInstallerContract.GOOGLE_APPS)

    /** The microG edition without the add-on, and a PcInstaller that has the install screen. */
    fun isOffered(context: Context): Boolean = isMicrogWithoutAddon() && hasInstaller(context)

    private fun isMicrogWithoutAddon(): Boolean =
        EDITION_MARKS.firstOrNull { File(SYSTEM_ROOT, it.first).isDirectory }?.second ?: false

    private fun hasInstaller(context: Context): Boolean =
        context.packageManager.resolveActivity(installIntent(), 0) != null

    /** [onIn] runs when PcInstaller says the add-on is installed or waits for the restart. */
    fun queryStatus(context: Context, onIn: () -> Unit) {
        runCatching {
            PcInstallerContract.STATUS_SOURCE.query(context, PcInstallerContract.GOOGLE_APPS) { status ->
                if (status != null && status in PcInstallerContract.STATUSES_IN) onIn()
            }
        }
    }

    /** RESULT_OK is installed; a cancel without an error is the person going back, and says nothing. */
    fun readOutcome(resultCode: Int, data: Intent?): GoogleAppsOutcome? {
        if (resultCode == Activity.RESULT_OK) return GoogleAppsOutcome.INSTALLED
        val error = data?.getStringExtra(PcInstallerContract.EXTRA_ERROR) ?: return null
        return ERRORS[error] ?: GoogleAppsOutcome.FAILED
    }
}
