/*
 * SPDX-FileCopyrightText: 2016 The CyanogenMod Project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.privacy

import android.location.LocationManager
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import com.google.android.setupdesign.items.SwitchItem
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.base.BaseSetupWizardActivity

class LocationSettingsActivity : BaseSetupWizardActivity() {

    private val locationAccess by lazy {
        itemAdapter.findItemById(R.id.location_item) as SwitchItem
    }
    private val locationAgpsAccess by lazy {
        itemAdapter.findItemById(R.id.location_agps_item) as SwitchItem
    }
    private val locationAccuracy by lazy {
        itemAdapter.findItemById(R.id.location_accuracy_item) as SwitchItem
    }

    private val onlineLocation by lazy {
        itemAdapter.findItemById(R.id.location_online_item) as SwitchItem
    }

    private val googleLocationAccuracy by lazy { GoogleLocationAccuracy(this) }
    private val microgOnlineLocation by lazy { MicrogOnlineLocation(this) }

    private val locationManager by lazy { getSystemService(LocationManager::class.java) }
    private val userManager by lazy { getSystemService(UserManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setDescriptionText(getString(R.string.location_summary))

        locationAgpsAccess.isVisible = userManager.isMainUser
        locationAccuracy.isVisible = googleLocationAccuracy.isAvailable
        onlineLocation.isVisible =
            !locationAccuracy.isVisible && microgOnlineLocation.isAvailable

        itemAdapter.setOnItemSelectedListener { item ->
            if (item is SwitchItem) {
                item.isChecked = !item.isChecked
            }
        }
    }

    override fun onResume() {
        super.onResume()
        var checked = locationManager.isLocationEnabled
        if (userManager.isManagedProfile) {
            checked =
                checked and userManager.hasUserRestriction(UserManager.DISALLOW_SHARE_LOCATION)
        }
        locationAccess.isChecked = checked
    }

    override fun onNextPressed() {
        locationManager.setLocationEnabledForUser(locationAccess.isChecked, Process.myUserHandle())
        if (userManager.isManagedProfile) {
            userManager.setUserRestriction(
                UserManager.DISALLOW_SHARE_LOCATION,
                !locationAccess.isChecked,
            )
        }
        saveLocationAccuracy()
        saveOnlineLocation()
        // Written after the consent: saving it, GmsCore also sets assisted_gps_enabled.
        Settings.Global.putInt(
            contentResolver,
            Settings.Global.ASSISTED_GPS_ENABLED,
            if (locationAgpsAccess.isChecked) 1 else 0,
        )
        super.onNextPressed()
    }

    private fun saveLocationAccuracy() {
        if (!locationAccuracy.isVisible) return
        googleLocationAccuracy.setEnabled(locationAccuracy.isChecked)
    }

    private fun saveOnlineLocation() {
        if (!onlineLocation.isVisible) return
        microgOnlineLocation.setEnabled(onlineLocation.isChecked)
    }

    override val layoutResId = R.layout.location_settings

    override val titleResId = R.string.setup_location

    override val iconResId = R.drawable.ic_location
}
