/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.backend.AccentChoice
import org.lineageos.setupwizard.pc.backend.AppearanceBackend
import org.lineageos.setupwizard.pc.backend.KeyboardBackend
import org.lineageos.setupwizard.pc.backend.LanguageBackend
import org.lineageos.setupwizard.pc.backend.PrivacyBackend
import org.lineageos.setupwizard.pc.backend.TaskbarBackend
import org.lineageos.setupwizard.pc.backend.TaskbarLayout
import org.lineageos.setupwizard.pc.backend.TimeBackend
import org.lineageos.setupwizard.pc.backend.UserBackend
import org.lineageos.setupwizard.util.SetupWizardUtils

/**
 * The state of the PC setup. Language, keyboard, time, appearance apply as soon as they are
 * picked; the name, the taskbar and the privacy choices apply when the person leaves their page,
 * so the bars do not restart while the setup is open.
 */
class PcSetupViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Application = application
    private val privacy = PrivacyBackend(application)

    lateinit var phase: PcPhase
        private set

    var index by mutableIntStateOf(0)
        private set

    /** 1 going forward, -1 going back: the pages slide the way the person moves. */
    var direction by mutableIntStateOf(1)
        private set

    var isFinished by mutableStateOf(false)
        private set

    /** Back on the first page of a piece that does not start the setup: the activity goes back. */
    var isBackRequested by mutableStateOf(false)
        private set

    /** The pages that start from what the live session had. */
    var keptPages: Set<PcPage> = emptySet()
        private set

    val page: PcPage
        get() = phase.pages[index]

    val stepNumber: Int
        get() = phase.offset + index + 1

    // Language
    var languageTag by mutableStateOf(LanguageBackend.readCurrentTag())
        private set

    // Keyboard
    var layoutDescriptor by mutableStateOf<String?>(null)
        private set
    var keyboardTest by mutableStateOf("")

    // Time
    var zoneId by mutableStateOf(TimeBackend.readTimeZoneId())
        private set
    var is24Hour by mutableStateOf(false)
        private set
    var isRtcLocal by mutableStateOf(false)
        private set

    // Name
    var name by mutableStateOf("")
    val hasGoogle: Boolean
        get() = SetupWizardUtils.hasGMS(context)
    var googleEmail by mutableStateOf<String?>(null)
        private set

    // Taskbar
    var taskbar by mutableStateOf(TaskbarLayout.TWO_BARS)
        private set

    // Appearance
    var nightMode by mutableIntStateOf(0)
        private set
    var accent by mutableStateOf<AccentChoice?>(null)
        private set

    // Privacy
    var isLocationOn by mutableStateOf(false)
    var isAccuracyOn by mutableStateOf(true)
    var isMetricsOn by mutableStateOf(true)
    val hasAccuracyChoice: Boolean
        get() = privacy.hasGoogleAccuracy || privacy.hasMicrogOnline

    // The Google edition asks for Google Location Accuracy, microG for its online location service.
    val accuracyTitle: Int
        get() = ACCURACY_TITLES.getValue(privacy.hasGoogleAccuracy)

    val accuracySummary: Int
        get() = ACCURACY_SUMMARIES.getValue(privacy.hasGoogleAccuracy)

    private var isStarted = false

    /** Reads the current values once; [carried] are the settings the installer put in place. */
    fun start(phase: PcPhase, carried: CarriedSettings?) {
        if (isStarted) return
        isStarted = true
        this.phase = phase
        keptPages = carried?.let(::findKeptPages).orEmpty()
        layoutDescriptor = KeyboardBackend.readCurrentDescriptor(context)
        is24Hour = TimeBackend.is24Hour(context)
        isRtcLocal = TimeBackend.isRtcLocal()
        name = UserBackend.readName(context)
        taskbar = TaskbarBackend.readLayout(context)
        nightMode = AppearanceBackend.readNightMode(context)
        accent = AppearanceBackend.readAccent(context)
        isLocationOn = privacy.isLocationOn()
        isMetricsOn = privacy.isMetricsOn()
        refreshGoogleAccount()
    }

    private fun findKeptPages(carried: CarriedSettings): Set<PcPage> =
        mapOf(
                PcPage.WELCOME to carried.localeTags.isNotEmpty(),
                PcPage.KEYBOARD to carried.keyboardLayouts.isNotEmpty(),
                PcPage.TIME to (carried.timeZone != null || carried.is24Hour != null),
                PcPage.APPEARANCE to (carried.nightMode != null),
            )
            .filterValues { it }
            .keys

    fun refreshGoogleAccount() {
        googleEmail = if (hasGoogle) UserBackend.findGoogleAccount(context)?.name else null
    }

    // Navigation

    /** What the main button does: Next on every page, and on the last one the end of the setup. */
    fun advance() = if (page == PcPage.READY) complete() else next()

    private fun next() {
        saveLeaving(page)
        move(+1)
    }

    fun skip() = move(+1)

    /** Back from the step after this piece: the last page is shown again. */
    fun resume() {
        isFinished = false
        isBackRequested = false
        direction = -1
        index = phase.pages.lastIndex
    }

    fun back() {
        if (index == 0) isBackRequested = true else move(-1)
    }

    private fun move(step: Int) {
        direction = step
        val target = index + step
        if (target >= phase.pages.size) {
            isFinished = true
            return
        }
        index = target
    }

    private val savers: Map<PcPage, () -> Unit> =
        mapOf(
            PcPage.NAME to { UserBackend.saveName(context, name) },
            PcPage.TASKBAR to ::saveTaskbar,
            PcPage.PRIVACY to ::savePrivacy,
        )

    private fun saveLeaving(page: PcPage) = savers[page]?.invoke()

    // Choices

    fun chooseLanguage(tag: String) {
        languageTag = tag
        LanguageBackend.saveLanguage(tag)
    }

    fun chooseLayout(descriptor: String) {
        layoutDescriptor = descriptor
        KeyboardBackend.saveLayout(context, descriptor)
    }

    fun chooseZone(id: String) {
        zoneId = id
        TimeBackend.saveTimeZone(context, id)
    }

    fun choose24Hour(isOn: Boolean) {
        is24Hour = isOn
        TimeBackend.save24Hour(context, isOn)
    }

    fun chooseRtcLocal(isOn: Boolean) {
        isRtcLocal = isOn
        TimeBackend.saveRtcLocal(isOn)
    }

    fun chooseTaskbar(layout: TaskbarLayout) {
        taskbar = layout
    }

    private fun saveTaskbar() {
        TaskbarBackend.saveLayout(context, taskbar)
    }

    fun chooseNightMode(mode: Int) {
        nightMode = mode
        AppearanceBackend.saveNightMode(context, mode)
    }

    fun chooseAccent(choice: AccentChoice?) {
        accent = choice
        AppearanceBackend.saveAccent(context, choice)
    }

    private fun savePrivacy() {
        privacy.saveLocation(isLocationOn, isAccuracyOn)
        privacy.saveMetrics(isMetricsOn)
    }

    /** The Ready page: the device and the user are set up, and the setup hands over to the launcher. */
    fun complete() {
        SetupWizardUtils.completeProvisioning(context, keepPresetColors = accent != null)
        isFinished = true
    }

    private companion object {
        val ACCURACY_TITLES = mapOf(true to R.string.location_accuracy_title, false to R.string.location_online_title)
        val ACCURACY_SUMMARIES =
            mapOf(true to R.string.location_accuracy_summary, false to R.string.location_online_summary)
    }
}
