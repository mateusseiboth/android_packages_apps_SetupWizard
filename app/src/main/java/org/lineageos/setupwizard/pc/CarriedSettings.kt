/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

import java.io.File
import java.util.TimeZone

/**
 * What the installer carried over from the live session, `/data/misc/pc-setup/carry.conf`: UTF-8
 * lines of `key=value`. A key that is missing, empty or not valid is simply not carried.
 */
data class CarriedSettings(
    val timeZone: String? = null,
    val localeTags: List<String> = emptyList(),
    val keyboardLayouts: List<String> = emptyList(),
    val nightMode: Int? = null,
    val is24Hour: Boolean? = null,
) {
    val isEmpty: Boolean
        get() = this == CarriedSettings()

    companion object {
        const val FILE = "/data/misc/pc-setup/carry.conf"

        private val NIGHT_MODES = setOf(0, 1, 2)
        private val HOUR_FORMATS = mapOf("0" to false, "1" to true)

        /** Reads the file; null when it is not there or cannot be read. */
        fun read(file: File = File(FILE)): CarriedSettings? =
            runCatching { file.takeIf { it.isFile }?.readText(Charsets.UTF_8) }
                .getOrNull()
                ?.let(::parse)

        fun parse(text: String): CarriedSettings {
            val values = text.lineSequence().mapNotNull(::parseLine).toMap()
            return CarriedSettings(
                timeZone = values["time_zone"]?.takeIf(::isTimeZone),
                localeTags = values["locales"].orEmpty().let(::splitList),
                keyboardLayouts = values["keyboard_layouts"].orEmpty().let(::splitList),
                nightMode = values["night_mode"]?.toIntOrNull()?.takeIf { it in NIGHT_MODES },
                is24Hour = HOUR_FORMATS[values["time_24h"]],
            )
        }

        private fun parseLine(line: String): Pair<String, String>? {
            val separator = line.indexOf('=')
            if (separator <= 0 || line.startsWith("#")) return null
            return line.substring(0, separator).trim() to line.substring(separator + 1).trim()
        }

        private fun splitList(value: String): List<String> =
            value.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        private fun isTimeZone(id: String): Boolean = id in TimeZone.getAvailableIDs()
    }
}
