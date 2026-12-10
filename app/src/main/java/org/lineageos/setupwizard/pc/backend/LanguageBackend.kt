/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.os.LocaleList
import com.android.internal.app.LocalePicker
import com.android.internal.app.LocaleStore
import java.util.Locale

/** A language, with its region when the language has several. */
data class LanguageRow(val tag: String, val name: String)

/** The languages the system is translated into, set the way the classic wizard's picker sets them. */
object LanguageBackend {

    fun findLanguages(context: Context): List<LanguageRow> =
        levelOf(context, parent = null).flatMap { language ->
            val regions = levelOf(context, language)
            if (regions.size > 1) regions else listOf(language)
        }.map { LanguageRow(it.locale.toLanguageTag(), it.fullNameNative) }
            // LocaleStore can list a locale on two levels (en-US as English and as a region of it).
            .distinctBy { it.tag }

    private fun levelOf(
        context: Context,
        parent: LocaleStore.LocaleInfo?,
    ): List<LocaleStore.LocaleInfo> =
        LocaleStore.getLevelLocales(context, emptySet(), parent, /* translatedOnly= */ true)
            .filterNot { LocaleList.isPseudoLocale(it.locale) }
            .sortedBy { it.fullNameNative }

    fun readCurrentTag(): String = Locale.getDefault().toLanguageTag()

    fun saveLanguage(tag: String) {
        LocalePicker.updateLocale(Locale.forLanguageTag(tag))
    }

    fun saveLanguages(tags: List<String>) {
        if (tags.isEmpty()) return
        LocalePicker.updateLocales(LocaleList.forLanguageTags(tags.joinToString(",")))
    }
}
