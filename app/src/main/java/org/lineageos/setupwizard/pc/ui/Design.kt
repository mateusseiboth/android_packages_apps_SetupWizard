/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import org.lineageos.setupwizard.R

// The look shared by the PC apps (Files, Installer, Network manager): big rounded cards on the
// window's container color, tonal icon tiles and pills. Kept in step with
// packages/apps/PcInstaller ui/Design.kt.

val CARD_SHAPE = RoundedCornerShape(28.dp)
val TILE_SHAPE = RoundedCornerShape(16.dp)
val ROW_SHAPE = RoundedCornerShape(16.dp)
val PILL_SHAPE = RoundedCornerShape(percent = 50)

/** An icon on a tonal rounded square. */
@Composable
fun IconTile(icon: ImageVector, size: Dp = 48.dp, isStrong: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val container = if (isStrong) colors.primary else colors.primaryContainer
    val content = if (isStrong) colors.onPrimary else colors.onPrimaryContainer
    Box(Modifier.size(size).clip(TILE_SHAPE).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

/** "Kept from your live session", on the pages that start from the live session's choices. */
@Composable
fun KeptChip(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(PILL_SHAPE)
            .background(colors.tertiaryContainer)
            .padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Check, null, tint = colors.onTertiaryContainer, modifier = Modifier.size(16.dp))
        Text(
            stringResource(R.string.pc_setup_kept_chip),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onTertiaryContainer,
        )
    }
}

/** A row of a list: a title, a line under it and something on the right, selectable with the keyboard. */
@Composable
fun ChoiceRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier
            .fillMaxWidth()
            .clip(ROW_SHAPE)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = ROW_SHAPE,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                summary?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
            trailing()
            if (isSelected) Icon(Icons.Outlined.Check, null, tint = colors.primary, modifier = Modifier.size(20.dp))
        }
    }
}

/** A switch row: what it does on the left, the switch on the right. */
@Composable
fun SwitchRow(
    title: String,
    summary: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth().clip(ROW_SHAPE).toggleable(value = isChecked, role = Role.Switch, onValueChange = onCheckedChange),
        shape = ROW_SHAPE,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Switch(checked = isChecked, onCheckedChange = null)
        }
    }
}

/** The outline a card takes when it is the selected one. */
@Composable
fun selectionBorder(isSelected: Boolean): BorderStroke =
    BorderStroke(
        if (isSelected) 2.dp else 1.dp,
        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    )
