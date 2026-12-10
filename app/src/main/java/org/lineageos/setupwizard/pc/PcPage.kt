/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

/** The pages of the PC setup, in order. */
enum class PcPage(val isSkippable: Boolean, val hasTextInput: Boolean = false) {
    WELCOME(isSkippable = false, hasTextInput = true),
    KEYBOARD(isSkippable = true, hasTextInput = true),
    NETWORK(isSkippable = true, hasTextInput = true),
    TIME(isSkippable = true, hasTextInput = true),
    NAME(isSkippable = true, hasTextInput = true),
    TASKBAR(isSkippable = true),
    APPEARANCE(isSkippable = true),
    PRIVACY(isSkippable = true),
    ACCESSIBILITY(isSkippable = true),
    READY(isSkippable = false),
}

private val POST_PAGES =
    listOf(PcPage.TASKBAR, PcPage.APPEARANCE, PcPage.PRIVACY, PcPage.ACCESSIBILITY, PcPage.READY)

/**
 * The part of the setup one activity run shows. The wizard script runs it in pieces so the
 * LineageOS pages that still matter on a PC (restore, screen lock) can sit between them, and the
 * Google edition runs only [GMS], after Google's own welcome, network and account pages.
 */
enum class PcPhase(val key: String, val pages: List<PcPage>, val offset: Int, val total: Int) {
    PRE(
        "pre",
        listOf(PcPage.WELCOME, PcPage.KEYBOARD, PcPage.NETWORK, PcPage.TIME, PcPage.NAME),
        offset = 0,
        total = 10,
    ),
    POST("post", POST_PAGES, offset = 5, total = 10),
    GMS(
        "gms",
        listOf(PcPage.KEYBOARD, PcPage.TIME, PcPage.NAME) + POST_PAGES,
        offset = 0,
        total = 8,
    );

    companion object {
        const val EXTRA = "pc_phase"

        fun of(key: String?): PcPhase = entries.firstOrNull { it.key == key } ?: PRE
    }
}
