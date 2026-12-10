/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import android.app.UiModeManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcSetupViewModel
import org.lineageos.setupwizard.pc.backend.AppearanceBackend

private data class ModeCard(val mode: Int, val icon: ImageVector, val title: Int)

private val MODES =
    listOf(
        ModeCard(UiModeManager.MODE_NIGHT_NO, Icons.Outlined.LightMode, R.string.pc_appearance_light),
        ModeCard(UiModeManager.MODE_NIGHT_YES, Icons.Outlined.DarkMode, R.string.pc_appearance_dark),
        ModeCard(UiModeManager.MODE_NIGHT_AUTO, Icons.Outlined.BrightnessAuto, R.string.pc_appearance_auto),
    )

/** Light, dark or automatic, and an accent color; both apply as soon as they are picked. */
@Composable
fun AppearancePage(viewModel: PcSetupViewModel) {
    PageColumn {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MODES.forEach { card ->
                ModeCardView(card, viewModel.nightMode == card.mode, Modifier.weight(1f)) {
                    viewModel.chooseNightMode(card.mode)
                }
            }
        }
        Text(
            stringResource(R.string.pc_appearance_accent),
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Swatch(color = null, isSelected = viewModel.accent == null) { viewModel.chooseAccent(null) }
            AppearanceBackend.ACCENTS.forEach { accent ->
                Swatch(Color(accent.seed), viewModel.accent == accent) { viewModel.chooseAccent(accent) }
            }
        }
        Text(
            stringResource(R.string.pc_appearance_wallpaper_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModeCardView(card: ModeCard, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.clip(TILE_SHAPE).selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = TILE_SHAPE,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainer,
        border = selectionBorder(isSelected),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(card.icon, size = 48.dp, isStrong = isSelected)
            Text(stringResource(card.title), style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** A round color, or the wallpaper's own colors when [color] is null. */
@Composable
private fun Swatch(color: Color?, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = color ?: colors.surfaceContainerHighest
    Box(
        Modifier.size(44.dp)
            .clip(CircleShape)
            .background(fill)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isSelected ->
                Icon(Icons.Outlined.Check, null, tint = if (color == null) colors.onSurface else Color.White, modifier = Modifier.size(22.dp))
            color == null ->
                Icon(Icons.Outlined.BrightnessAuto, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
