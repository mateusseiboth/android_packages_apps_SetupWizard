/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.privacy

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

/**
 * microG's online location service: Wi-Fi and cell lookups through an Ichnaea style server.
 *
 * microG's network location provider estimates the location from nearby Wi-Fi access points and
 * cell towers, and needs an online service for it on a PC without GPS. Its release build lists
 * several services (Positon, BeaconDB, custom) and none of them is picked by itself, so
 * NetworkLocationService finds no endpoint and posts "Configuration needed" instead.
 *
 * The settings live in the location table of microG's SettingsProvider
 * (content://com.google.android.gms.microg.settings/location), the same keys microG's own location
 * screen writes through LocationSettings: location_online_source and location_wifi_mls /
 * location_cell_mls. The provider wants microG's signature permission
 * com.google.android.gms.permission.WRITE_SETTINGS; the wizard runs as android.uid.system, which
 * the framework lets through.
 *
 * Google's GmsCore has no such provider, which is what tells microG apart here.
 */
class MicrogOnlineLocation(private val context: Context) {

    val isAvailable: Boolean
        get() = context.packageManager.resolveContentProvider(
            AUTHORITY,
            PackageManager.ComponentInfoFlags.of(0),
        )?.packageName == GMS_PACKAGE

    /**
     * On: Positon, the service microG marks as suggested, for Wi-Fi and cell lookups.
     * Off: no online lookups at all, so microG neither sends identifiers nor asks for a service.
     */
    fun setEnabled(enabled: Boolean) {
        val values = ContentValues().apply {
            put(ONLINE_SOURCE, SOURCE_POSITON.takeIf { enabled })
            put(WIFI_ONLINE, enabled)
            put(CELL_ONLINE, enabled)
        }
        runCatching { context.contentResolver.update(LOCATION_URI, values, null, null) }
            .onFailure { Log.e(TAG, "Unable to save microG online location service", it) }
    }

    companion object {
        private const val TAG = "MicrogOnlineLocation"

        private const val GMS_PACKAGE = "com.google.android.gms"
        private const val AUTHORITY = "$GMS_PACKAGE.microg.settings"
        private val LOCATION_URI: Uri = Uri.parse("content://$AUTHORITY/location")

        // org.microg.gms.settings.SettingsContract.Location
        private const val ONLINE_SOURCE = "location_online_source"
        private const val WIFI_ONLINE = "location_wifi_mls"
        private const val CELL_ONLINE = "location_cell_mls"

        // Source id from the online sources list built into microG's release
        private const val SOURCE_POSITON = "positon"
    }
}
