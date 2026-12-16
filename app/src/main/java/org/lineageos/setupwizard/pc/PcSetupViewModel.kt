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
import org.lineageos.setupwizard.pc.backend.GoogleAppsBackend
import org.lineageos.setupwizard.pc.backend.GoogleAppsOutcome
import org.lineageos.setupwizard.pc.backend.KeyboardBackend
import org.lineageos.setupwizard.pc.backend.LanguageBackend
import org.lineageos.setupwizard.pc.backend.LockBackend
import org.lineageos.setupwizard.pc.backend.LockKind
import org.lineageos.setupwizard.pc.backend.LockProblem
import org.lineageos.setupwizard.pc.backend.PrivacyBackend
import org.lineageos.setupwizard.pc.backend.TaskbarBackend
import org.lineageos.setupwizard.pc.backend.TaskbarLayout
import org.lineageos.setupwizard.pc.backend.TimeBackend
import org.lineageos.setupwizard.pc.backend.UserBackend
import org.lineageos.setupwizard.util.SetupWizardUtils

/**
 * The state of the PC setup. Language, keyboard, time, appearance apply as soon as they are
 * picked; the name, the screen lock and the privacy choices apply when the person leaves their page,
 * and the taskbar when the setup ends, so the bars do not restart while the setup is open.
 */
class PcSetupViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Application = application
    private val privacy = PrivacyBackend(application)
    private val lock = LockBackend(application)

    lateinit var phase: PcPhase
        private set

    var index by mutableIntStateOf(0)
        private set

    /** 1 going forward, -1 going back: the pages slide the way the person moves. */
    var direction by mutableIntStateOf(1)
        private set

    var isFinished by mutableStateOf(false)
        private set

    /** The pages that start from what the live session had. */
    var keptPages: Set<PcPage> = emptySet()
        private set

    // Pages of the phase this system does not show: the moves step over them.
    private var hiddenPages: Set<PcPage> = emptySet()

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

    // Google apps: what PcInstaller said after the install, kept for Back and a recreated window.
    var googleAppsOutcome by mutableStateOf<GoogleAppsOutcome?>(null)
        private set

    // Taskbar
    var taskbar by mutableStateOf(TaskbarLayout.TWO_BARS)
        private set

    // Screen lock
    var lockKind by mutableStateOf(LockKind.NONE)
        private set
    var lockEntry by mutableStateOf("")
        private set
    var lockConfirm by mutableStateOf("")
        private set
    var lockProblem by mutableStateOf<LockProblem?>(null)
        private set
    var isLockFailed by mutableStateOf(false)
        private set

    /** A lock set before this setup run (in Settings, or by a run of the setup that was stopped). */
    var isLockSetBefore by mutableStateOf(false)
        private set

    // The lock this run set, so going back and choosing again replaces it.
    private var appliedLock: Pair<LockKind, String>? = null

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
        findGoogleAppsPage()
        layoutDescriptor = KeyboardBackend.readCurrentDescriptor(context)
        is24Hour = TimeBackend.is24Hour(context)
        isRtcLocal = TimeBackend.isRtcLocal()
        name = UserBackend.readName(context)
        taskbar = TaskbarBackend.readPending(context) ?: TaskbarBackend.readLayout(context)
        isLockSetBefore = lock.isSecure()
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

    /**
     * The Google apps page is decided when the setup starts: hidden off the microG edition, with the
     * add-on in, or without PcInstaller. PcInstaller's answer comes long before the page, and once it
     * shows it stays, so the person never sees it vanish.
     */
    private fun findGoogleAppsPage() {
        if (PcPage.GOOGLE_APPS !in phase.pages) return
        if (!GoogleAppsBackend.isOffered(context)) return hidePage(PcPage.GOOGLE_APPS)
        GoogleAppsBackend.queryStatus(context) { if (page != PcPage.GOOGLE_APPS) hidePage(PcPage.GOOGLE_APPS) }
    }

    private fun hidePage(hidden: PcPage) {
        hiddenPages = hiddenPages + hidden
    }

    fun showGoogleAppsOutcome(outcome: GoogleAppsOutcome?) {
        googleAppsOutcome = outcome
    }

    fun refreshGoogleAccount() {
        googleEmail = if (hasGoogle) UserBackend.findGoogleAccount(context)?.name else null
    }

    // Navigation

    /** What the main button does: Next on every page, and on the last one the end of the setup. */
    fun advance() = if (page == PcPage.READY) complete() else next()

    private fun next() {
        if (checks[page]?.invoke() == false) return
        saveLeaving(page)
        move(+1)
    }

    /** Skip leaves the page's setting as it was: a taskbar layout picked there is dropped. */
    fun skip() {
        if (page == PcPage.TASKBAR) dropTaskbarChoice()
        move(+1)
    }

    /** Back from the step after this piece: the last page is shown again. */
    fun resume() {
        isFinished = false
        direction = -1
        index = phase.pages.lastIndex
    }

    // The wizard manager starts each piece clearing the ones before it, so the first page of a piece
    // has nowhere to go back to.
    fun back() {
        if (index > 0) move(-1)
    }

    private fun move(step: Int) {
        val target = findTarget(step)
        if (target < 0) return
        direction = step
        if (target >= phase.pages.size) {
            isFinished = true
            return
        }
        index = target
    }

    // The next page this system shows, or an index off either end of the phase.
    private fun findTarget(step: Int): Int =
        generateSequence(index + step) { it + step }.first { it !in phase.pages.indices || phase.pages[it] !in hiddenPages }

    private val savers: Map<PcPage, () -> Unit> =
        mapOf(
            PcPage.NAME to { UserBackend.saveName(context, name) },
            PcPage.PRIVACY to ::savePrivacy,
        )

    private fun saveLeaving(page: PcPage) = savers[page]?.invoke()

    // Pages that may refuse to be left: the screen lock, until what was typed is a lock.
    private val checks: Map<PcPage, () -> Boolean> = mapOf(PcPage.SCREEN_LOCK to ::applyLock)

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
        TaskbarBackend.savePending(context, layout)
    }

    private fun dropTaskbarChoice() {
        TaskbarBackend.clearPending(context)
        taskbar = TaskbarBackend.readLayout(context)
    }

    fun chooseLockKind(kind: LockKind) {
        lockKind = kind
        lockEntry = ""
        lockConfirm = ""
        clearLockProblem()
    }

    fun updateLockEntry(text: String) {
        lockEntry = text
        clearLockProblem()
    }

    fun updateLockConfirm(text: String) {
        lockConfirm = text
        clearLockProblem()
    }

    private fun clearLockProblem() {
        lockProblem = null
        isLockFailed = false
    }

    /**
     * Sets the chosen lock when the page is left. A lock set before this run is left alone (the page
     * only says so), and choosing the same lock again sets nothing.
     */
    private fun applyLock(): Boolean {
        if (isLockSetBefore) return true
        val chosen = if (lockKind == LockKind.NONE) null else lockKind to lockEntry
        if (chosen == appliedLock) return true
        LockBackend.problemOf(lockKind, lockEntry, lockConfirm)?.let {
            lockProblem = it
            return false
        }
        if (!lock.save(lockKind, lockEntry, appliedLock)) {
            isLockFailed = true
            return false
        }
        appliedLock = chosen
        return true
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
        TaskbarBackend.applyPending(context)
        SetupWizardUtils.completeProvisioning(context, keepPresetColors = accent != null)
        isFinished = true
    }

    private companion object {
        val ACCURACY_TITLES = mapOf(true to R.string.location_accuracy_title, false to R.string.location_online_title)
        val ACCURACY_SUMMARIES =
            mapOf(true to R.string.location_accuracy_summary, false to R.string.location_online_summary)
    }
}
