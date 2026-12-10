/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.provider.Settings

/**
 * The taskbar layouts of Settings > System > Taskbar (PcBarLayout in packages/apps/Settings) and
 * the two Settings.Secure keys it writes. The classic flag counts only with the single bar.
 */
enum class TaskbarLayout(val isSingleBar: Boolean, val isClassicBar: Boolean) {
    TWO_BARS(isSingleBar = false, isClassicBar = false),
    SINGLE_BAR(isSingleBar = true, isClassicBar = false),
    CLASSIC(isSingleBar = true, isClassicBar = true);

    companion object {
        fun of(isSingleBar: Boolean, isClassicBar: Boolean): TaskbarLayout =
            entries.first { it.isSingleBar == isSingleBar && (!isSingleBar || it.isClassicBar == isClassicBar) }
    }
}

object TaskbarBackend {

    private const val SINGLE_BAR = "pc_single_bar"
    private const val CLASSIC_BAR = "pc_classic_bar"

    fun readLayout(context: Context): TaskbarLayout =
        TaskbarLayout.of(readFlag(context, SINGLE_BAR), readFlag(context, CLASSIC_BAR))

    /**
     * Classic first when the single bar is going on and last when it is going off, so the bar
     * restarts once, as in Settings.
     */
    fun saveLayout(context: Context, layout: TaskbarLayout) {
        val writes =
            listOf(CLASSIC_BAR to layout.isClassicBar, SINGLE_BAR to layout.isSingleBar)
                .let { if (layout.isSingleBar) it else it.reversed() }
        writes.forEach { (key, isOn) -> writeFlag(context, key, isOn) }
    }

    private fun readFlag(context: Context, key: String): Boolean =
        Settings.Secure.getInt(context.contentResolver, key, 0) != 0

    private fun writeFlag(context: Context, key: String, isOn: Boolean) {
        Settings.Secure.putInt(context.contentResolver, key, if (isOn) 1 else 0)
    }
}
