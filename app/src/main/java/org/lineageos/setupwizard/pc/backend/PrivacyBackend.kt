/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.location.LocationManager
import android.os.Process
import org.lineageos.setupwizard.KEY_SEND_METRICS
import org.lineageos.setupwizard.SetupWizardApp
import org.lineageos.setupwizard.privacy.GoogleLocationAccuracy
import org.lineageos.setupwizard.privacy.MicrogOnlineLocation

/** The consents of the classic Location and LineageOS features pages, written by the same code. */
class PrivacyBackend(private val context: Context) {

    private val googleAccuracy by lazy { GoogleLocationAccuracy(context) }
    private val microgOnline by lazy { MicrogOnlineLocation(context) }
    private val location by lazy { context.getSystemService(LocationManager::class.java) }

    val hasGoogleAccuracy: Boolean
        get() = googleAccuracy.isAvailable

    val hasMicrogOnline: Boolean
        get() = !hasGoogleAccuracy && microgOnline.isAvailable

    fun isLocationOn(): Boolean = location.isLocationEnabled

    /** On unless the person turned it off on an earlier visit, as on the classic page. */
    fun isMetricsOn(): Boolean =
        SetupWizardApp.settingsBundle.getBoolean(KEY_SEND_METRICS, true)

    fun saveMetrics(isOn: Boolean) {
        SetupWizardApp.settingsBundle.putBoolean(KEY_SEND_METRICS, isOn)
    }

    fun saveLocation(isOn: Boolean, isAccuracyOn: Boolean) {
        location.setLocationEnabledForUser(isOn, Process.myUserHandle())
        if (hasGoogleAccuracy) googleAccuracy.setEnabled(isAccuracyOn)
        if (hasMicrogOnline) microgOnline.setEnabled(isAccuracyOn)
    }
}
