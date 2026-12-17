/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

/** The pages of the PC setup, in order. */
enum class PcPage(val isSkippable: Boolean, val hasTextInput: Boolean = false) {
    WELCOME(isSkippable = false, hasTextInput = true),
    ACCESSIBILITY(isSkippable = true),
    KEYBOARD(isSkippable = true, hasTextInput = true),
    NETWORK(isSkippable = true, hasTextInput = true),
    GOOGLE_APPS(isSkippable = true),
    TIME(isSkippable = true, hasTextInput = true),
    NAME(isSkippable = true, hasTextInput = true),
    RESTORE(isSkippable = true),
    SCREEN_LOCK(isSkippable = true, hasTextInput = true),
    TASKBAR(isSkippable = true),
    APPEARANCE(isSkippable = true),
    PRIVACY(isSkippable = true),
    READY(isSkippable = false),
}

private val POST_PAGES = listOf(PcPage.TASKBAR, PcPage.APPEARANCE, PcPage.PRIVACY, PcPage.READY)

// A person added after the first one (login screen or Settings > Users) sets up only their own
// session. Network, the Google apps add-on, the time zone and the hardware clock belong to the
// whole device, and the first person already chose them.
private val USER_PRE_PAGES = listOf(PcPage.WELCOME, PcPage.ACCESSIBILITY, PcPage.KEYBOARD, PcPage.NAME)
private val USER_POST_PAGES = listOf(PcPage.RESTORE, PcPage.SCREEN_LOCK) + POST_PAGES
private val USER_TOTAL = USER_PRE_PAGES.size + USER_POST_PAGES.size

/**
 * The part of the setup one activity run shows. The wizard script runs it in pieces so the
 * LineageOS pages that still matter on a PC (device specific, biometrics) can sit between them, and the
 * Google edition runs only [GMS], after Google's own welcome, network and account pages.
 */
enum class PcPhase(val key: String, val pages: List<PcPage>, val offset: Int, val total: Int) {
    // Accessibility comes right after the language: someone who needs it finds it before anything else.
    // Google apps follows the network, as its install downloads; it is shown on the microG edition only.
    PRE(
        "pre",
        listOf(
            PcPage.WELCOME,
            PcPage.ACCESSIBILITY,
            PcPage.KEYBOARD,
            PcPage.NETWORK,
            PcPage.GOOGLE_APPS,
            PcPage.TIME,
            PcPage.NAME,
        ),
        offset = 0,
        total = 13,
    ),
    // Restore and the screen lock are pages of this window, in its card, instead of the LineageOS
    // pages they were.
    POST("post", listOf(PcPage.RESTORE, PcPage.SCREEN_LOCK) + POST_PAGES, offset = 7, total = 13),
    GMS(
        "gms",
        listOf(PcPage.ACCESSIBILITY, PcPage.KEYBOARD, PcPage.TIME, PcPage.NAME) + POST_PAGES,
        offset = 0,
        total = 8,
    ),
    // The two pieces of raw/pc_wizard_script_user.xml, with biometrics between them as for the first person.
    USER_PRE("user_pre", USER_PRE_PAGES, offset = 0, total = USER_TOTAL),
    USER_POST("user_post", USER_POST_PAGES, offset = USER_PRE_PAGES.size, total = USER_TOTAL),
    // After Google's setup for an added person (raw/wizard_script_user.xml), which shows no language page.
    GMS_USER("gms_user", USER_PRE_PAGES + USER_POST_PAGES, offset = 0, total = USER_TOTAL);

    companion object {
        const val EXTRA = "pc_phase"

        fun of(key: String?): PcPhase = entries.firstOrNull { it.key == key } ?: PRE
    }
}
