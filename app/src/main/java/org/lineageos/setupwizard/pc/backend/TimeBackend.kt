/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.DateFormat
import com.android.settingslib.datetime.ZoneGetter
import java.util.TimeZone

/** One row of the time zone list. */
data class ZoneRow(val id: String, val name: String, val offset: String, val offsetMillis: Int)

/** Time zone, hour format and the hardware clock, written where Settings > Date & time writes them. */
object TimeBackend {

    private const val KEY_ID = "id"
    private const val KEY_NAME = "name"
    private const val KEY_GMT = "gmt"
    private const val KEY_OFFSET = "offset"

    private const val HOURS_12 = "12"
    private const val HOURS_24 = "24"

    // Dual boot with Windows: system_server reads it at boot and writes the RTC in local time.
    // Settings > System > Date & time > Hardware clock in local time is the same property.
    private const val RTC_LOCAL_PROPERTY = "persist.sys.pc.rtc_local"
    private const val RTC_LOCAL_BOOT_PROPERTY = "ro.boot.pc.rtc_local"

    fun findZones(context: Context): List<ZoneRow> =
        ZoneGetter.getZonesList(context)
            .map(::buildRow)
            .sortedWith(compareBy({ it.offsetMillis }, { it.name }))

    private fun buildRow(zone: Map<String, Any?>) =
        ZoneRow(
            id = zone[KEY_ID] as String,
            name = zone[KEY_NAME] as String,
            offset = zone[KEY_GMT] as String,
            offsetMillis = zone[KEY_OFFSET] as? Int ?: 0,
        )

    fun readTimeZoneId(): String = TimeZone.getDefault().id

    fun saveTimeZone(context: Context, id: String) {
        if (readTimeZoneId() == id) return
        context.getSystemService(AlarmManager::class.java).setTimeZone(id)
    }

    fun is24Hour(context: Context): Boolean = DateFormat.is24HourFormat(context)

    fun save24Hour(context: Context, is24Hour: Boolean) {
        Settings.System.putString(
            context.contentResolver,
            Settings.System.TIME_12_24,
            if (is24Hour) HOURS_24 else HOURS_12,
        )
        context.sendBroadcast(
            Intent(Intent.ACTION_TIME_CHANGED)
                .putExtra(
                    Intent.EXTRA_TIME_PREF_24_HOUR_FORMAT,
                    if (is24Hour) {
                        Intent.EXTRA_TIME_PREF_VALUE_USE_24_HOUR
                    } else {
                        Intent.EXTRA_TIME_PREF_VALUE_USE_12_HOUR
                    },
                )
        )
    }

    fun isRtcLocal(): Boolean =
        SystemProperties.getBoolean(
            RTC_LOCAL_PROPERTY,
            SystemProperties.getBoolean(RTC_LOCAL_BOOT_PROPERTY, false),
        )

    fun saveRtcLocal(isLocal: Boolean) {
        SystemProperties.set(RTC_LOCAL_PROPERTY, if (isLocal) "1" else "0")
    }
}
