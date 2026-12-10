/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcSetupViewModel
import org.lineageos.setupwizard.pc.backend.KeyboardBackend
import org.lineageos.setupwizard.pc.backend.LanguageBackend
import org.lineageos.setupwizard.pc.backend.LanguageRow
import org.lineageos.setupwizard.pc.backend.LayoutRow
import org.lineageos.setupwizard.pc.backend.TimeBackend
import org.lineageos.setupwizard.pc.backend.ZoneRow

@Composable
fun WelcomePage(viewModel: PcSetupViewModel) {
    val context = LocalContext.current
    val languages by produceState(emptyList<LanguageRow>()) {
        value = withContext(Dispatchers.Default) { LanguageBackend.findLanguages(context) }
    }
    val spec =
        remember(viewModel.languageTag) {
            RowSpec<LanguageRow>(
                key = { it.tag },
                title = { it.name },
                isSelected = { it.tag.equals(viewModel.languageTag, ignoreCase = true) },
            )
        }
    SearchList(
        items = languages,
        spec = spec,
        searchHint = stringResource(R.string.pc_welcome_search),
        emptyText = stringResource(R.string.pc_welcome_empty),
        onSelect = { viewModel.chooseLanguage(it.tag) },
    )
}

@Composable
fun KeyboardPage(viewModel: PcSetupViewModel) {
    val context = LocalContext.current
    val layouts by produceState(emptyList<LayoutRow>()) {
        value = withContext(Dispatchers.Default) { KeyboardBackend.findLayouts(context) }
    }
    val hasKeyboard = remember { KeyboardBackend.hasKeyboard(context) }
    val spec =
        remember(viewModel.layoutDescriptor) {
            RowSpec<LayoutRow>(
                key = { it.descriptor },
                title = { it.label },
                isSelected = { it.descriptor == viewModel.layoutDescriptor },
            )
        }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            SearchList(
                items = layouts,
                spec = spec,
                searchHint = stringResource(R.string.pc_keyboard_search),
                emptyText = stringResource(R.string.pc_keyboard_empty),
                onSelect = { viewModel.chooseLayout(it.descriptor) },
            )
        }
        if (!hasKeyboard) {
            Text(
                stringResource(R.string.pc_keyboard_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = viewModel.keyboardTest,
            onValueChange = { viewModel.keyboardTest = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.pc_keyboard_test)) },
            singleLine = true,
        )
    }
}

@Composable
fun TimePage(viewModel: PcSetupViewModel) {
    val context = LocalContext.current
    val zones by produceState(emptyList<ZoneRow>()) {
        value = withContext(Dispatchers.Default) { TimeBackend.findZones(context) }
    }
    val spec =
        remember(viewModel.zoneId) {
            RowSpec<ZoneRow>(
                key = { it.id },
                title = { it.name },
                summary = { it.offset },
                isSelected = { it.id == viewModel.zoneId },
            )
        }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).heightIn(min = 160.dp)) {
            SearchList(
                items = zones,
                spec = spec,
                searchHint = stringResource(R.string.pc_time_search),
                emptyText = stringResource(R.string.pc_time_empty),
                onSelect = { viewModel.chooseZone(it.id) },
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SwitchRow(
                title = stringResource(R.string.pc_time_24h_title),
                summary = stringResource(R.string.pc_time_24h_summary),
                isChecked = viewModel.is24Hour,
                onCheckedChange = viewModel::choose24Hour,
                modifier = Modifier.weight(1f),
            )
            SwitchRow(
                title = stringResource(R.string.pc_time_rtc_title),
                summary = stringResource(R.string.pc_time_rtc_summary),
                isChecked = viewModel.isRtcLocal,
                onCheckedChange = viewModel::chooseRtcLocal,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
