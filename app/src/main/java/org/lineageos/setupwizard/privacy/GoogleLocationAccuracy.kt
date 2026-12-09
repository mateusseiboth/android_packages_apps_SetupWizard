/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.privacy

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

/**
 * Google Location Accuracy: the user's consent for Google's network location provider.
 *
 * GmsCore keeps it in the partner table of its com.google.settings provider, row
 * network_location_opt_in, and its network provider watches that row: without "1" the network
 * provider stays not allowed and a PC without GPS gets no location at all. Google's setup
 * (the Google services screen in GmsCore) and GmsCore's own Location Accuracy screen write
 * this same row. The provider needs a signature permission of Google's; the wizard runs as
 * android.uid.system, which the framework lets through.
 *
 * microG has no such consent: it declares com.google.settings too, but not Google's
 * Location Accuracy screen, which is what tells the two apart here.
 */
class GoogleLocationAccuracy(private val context: Context) {

    val isAvailable: Boolean
        get() = context.packageManager.resolveActivity(
            Intent(ACTION_LOCATION_ACCURACY).setPackage(GMS_PACKAGE),
            PackageManager.ResolveInfoFlags.of(0),
        ) != null

    fun setEnabled(enabled: Boolean) {
        val values = ContentValues().apply {
            put(COLUMN_NAME, NETWORK_LOCATION_OPT_IN)
            put(COLUMN_VALUE, if (enabled) "1" else "0")
        }
        runCatching { context.contentResolver.insert(PARTNER_URI, values) }
            .onFailure { Log.e(TAG, "Unable to save Google Location Accuracy", it) }
    }

    companion object {
        private const val TAG = "GoogleLocationAccuracy"

        private const val GMS_PACKAGE = "com.google.android.gms"
        private const val ACTION_LOCATION_ACCURACY =
            "com.google.android.gms.location.settings.LOCATION_ACCURACY"

        private val PARTNER_URI: Uri = Uri.parse("content://com.google.settings/partner")
        private const val COLUMN_NAME = "name"
        private const val COLUMN_VALUE = "value"
        private const val NETWORK_LOCATION_OPT_IN = "network_location_opt_in"
    }
}
