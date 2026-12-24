/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay
import org.lineageos.setupwizard.ACTION_RESTORE_FROM_BACKUP
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcSetupViewModel
import org.lineageos.setupwizard.pc.backend.GoogleAppsBackend
import org.lineageos.setupwizard.pc.backend.GoogleAppsOutcome
import org.lineageos.setupwizard.pc.backend.TaskbarLayout
import org.lineageos.setupwizard.pc.backend.UserBackend
import org.lineageos.setupwizard.pc.backend.WifiBackend

/** The name the login screen shows; with Google apps, the Google account too. */
@Composable
fun NamePage(viewModel: PcSetupViewModel, activity: Activity) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    PageColumn {
        OutlinedTextField(
            value = viewModel.name,
            onValueChange = { viewModel.name = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(stringResource(R.string.pc_name_label)) },
            singleLine = true,
            shape = TILE_SHAPE,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Next),
        )
        if (viewModel.hasGoogle) GoogleAccountCard(viewModel, activity)
    }
}

/**
 * The Google sign-in is Google's own: this opens the add-account flow of Google Play services, the
 * one the Google setup runs, and shows the account once it is there.
 */
@Composable
private fun GoogleAccountCard(viewModel: PcSetupViewModel, activity: Activity) {
    val email = viewModel.googleEmail
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = TILE_SHAPE, color = colors.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.pc_name_google_title), style = MaterialTheme.typography.titleMedium)
            Text(
                email?.let { stringResource(R.string.pc_name_google_signed_in, it) }
                    ?: stringResource(R.string.pc_name_google_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (email == null) {
                OutlinedButton(onClick = { UserBackend.startGoogleSignIn(activity, viewModel::refreshGoogleAccount) }) {
                    Text(stringResource(R.string.pc_name_google_button))
                }
            }
        }
    }
}

private const val ONLINE_REFRESH_MILLIS = 2000L

/**
 * The Google apps add-on, on the microG edition: Install opens PcInstaller's install screen (size,
 * download, apply), which comes back here; Skip goes on and nothing asks again. Without internet the
 * button waits for a connection. The add-on is applied at the next restart.
 */
@Composable
fun GoogleAppsPage(viewModel: PcSetupViewModel) {
    val context = LocalContext.current
    var isOnline by remember { mutableStateOf(WifiBackend.isOnline(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            isOnline = WifiBackend.isOnline(context)
            delay(ONLINE_REFRESH_MILLIS)
        }
    }
    val installer =
        rememberLauncherForActivityResult(StartActivityForResult()) {
            viewModel.showGoogleAppsOutcome(GoogleAppsBackend.readOutcome(it.resultCode, it.data))
        }
    val outcome = viewModel.googleAppsOutcome
    PageColumn {
        PageNote(stringResource(R.string.pc_google_certification))
        if (outcome != GoogleAppsOutcome.INSTALLED) {
            Button(onClick = { startInstall(installer, viewModel) }, enabled = isOnline) {
                Text(stringResource(R.string.pc_google_install))
            }
        }
        if (!isOnline && outcome != GoogleAppsOutcome.INSTALLED) PageNote(stringResource(R.string.pc_google_offline))
        outcome?.let { PageNote(stringResource(it.message)) }
    }
}

private fun startInstall(installer: ActivityResultLauncher<Intent>, viewModel: PcSetupViewModel) {
    viewModel.showGoogleAppsOutcome(null)
    // PcInstaller removed since the page was decided: the page says so and the setup goes on.
    runCatching { installer.launch(GoogleAppsBackend.installIntent()) }
        .onFailure { viewModel.showGoogleAppsOutcome(GoogleAppsOutcome.FAILED) }
}

@Composable
private fun PageNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The location and diagnostics choices of the classic setup, on one page. */
@Composable
fun PrivacyPage(viewModel: PcSetupViewModel) {
    PageColumn {
        SwitchRow(
            title = stringResource(R.string.location_access_title),
            summary = stringResource(R.string.location_access_summary),
            isChecked = viewModel.isLocationOn,
            onCheckedChange = { viewModel.isLocationOn = it },
        )
        if (viewModel.hasAccuracyChoice) {
            SwitchRow(
                title = stringResource(viewModel.accuracyTitle),
                summary = stringResource(viewModel.accuracySummary),
                isChecked = viewModel.isAccuracyOn,
                onCheckedChange = { viewModel.isAccuracyOn = it },
            )
        }
        SwitchRow(
            title = stringResource(R.string.services_metrics_title),
            summary = stringResource(R.string.pc_privacy_metrics_summary, stringResource(R.string.os_name)),
            isChecked = viewModel.isMetricsOn,
            onCheckedChange = { viewModel.isMetricsOn = it },
        )
    }
}

/** What the Ctrl+Alt+Z key combination does: the accessibility shortcut, once a feature is set for it. */
@Composable
fun AccessibilityPage(activity: Activity) {
    val colors = MaterialTheme.colorScheme
    PageColumn {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Ctrl", "Alt", "Z").forEach { KeyCap(it) }
        }
        Text(stringResource(R.string.pc_access_body), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
        OutlinedButton(onClick = { openAccessibilitySettings(activity) }) {
            Text(stringResource(R.string.pc_access_open))
        }
    }
}

internal fun openAccessibilitySettings(activity: Activity) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    intent.resolveActivity(activity.packageManager)?.let { activity.startActivity(intent) }
}

@Composable
private fun KeyCap(label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = TILE_SHAPE,
        color = colors.surfaceContainerHigh,
        border = selectionBorder(false),
        shadowElevation = 1.dp,
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Restore from a backup: the backup app (Seedvault) opens over the setup and comes back to it. The
 * page says so when no backup app is installed.
 */
@Composable
fun RestorePage(activity: Activity) {
    val colors = MaterialTheme.colorScheme
    val restore = remember { Intent(ACTION_RESTORE_FROM_BACKUP) }
    val hasRestore = remember { restore.resolveActivity(activity.packageManager) != null }
    PageColumn {
        Text(
            stringResource(R.string.intro_restore_subtitle, stringResource(R.string.os_name)),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
        )
        if (hasRestore) {
            OutlinedButton(onClick = { activity.startActivity(restore) }) {
                Text(stringResource(R.string.intro_restore_button))
            }
        } else {
            Text(
                stringResource(R.string.pc_restore_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** What was chosen, and Start. */
@Composable
fun ReadyPage(viewModel: PcSetupViewModel) {
    val summary =
        listOf(
            R.string.pc_ready_language to Locale.getDefault().displayName,
            R.string.pc_ready_time_zone to TimeZone.getDefault().displayName,
            R.string.pc_ready_name to viewModel.name.trim().ifEmpty { "-" },
            R.string.pc_ready_taskbar to stringResource(taskbarTitle(viewModel.taskbar)),
        )
    PageColumn {
        summary.forEach { (label, value) -> SummaryLine(stringResource(label), value) }
        Text(
            stringResource(R.string.pc_ready_hint),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val TASKBAR_TITLES =
    mapOf(
        TaskbarLayout.TWO_BARS to R.string.pc_taskbar_two,
        TaskbarLayout.SINGLE_BAR to R.string.pc_taskbar_single,
        TaskbarLayout.CLASSIC to R.string.pc_taskbar_classic,
    )

private fun taskbarTitle(layout: TaskbarLayout): Int = TASKBAR_TITLES.getValue(layout)

@Composable
private fun SummaryLine(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(ROW_SHAPE).background(colors.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
