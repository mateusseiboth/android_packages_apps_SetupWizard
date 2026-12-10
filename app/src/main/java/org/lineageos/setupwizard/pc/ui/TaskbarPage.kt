/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcSetupViewModel
import org.lineageos.setupwizard.pc.backend.TaskbarLayout

private data class LayoutCard(val layout: TaskbarLayout, val preview: Int, val title: Int)

// The previews are the ones of Settings > System > Taskbar (pc_bar_preview_*), copied as
// pc_setup_bar_preview_*.
private val CARDS =
    listOf(
        LayoutCard(TaskbarLayout.SINGLE_BAR, R.drawable.pc_setup_bar_preview_single_bar, R.string.pc_taskbar_single),
        LayoutCard(TaskbarLayout.TWO_BARS, R.drawable.pc_setup_bar_preview_two_bars, R.string.pc_taskbar_two),
        LayoutCard(TaskbarLayout.CLASSIC, R.drawable.pc_setup_bar_preview_classic, R.string.pc_taskbar_classic),
    )

/** Three cards, one per layout, each with its live preview; the choice is written when the page is left. */
@Composable
fun TaskbarPage(viewModel: PcSetupViewModel) {
    PageColumn {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CARDS.forEach { card ->
                LayoutCardView(card, viewModel.taskbar == card.layout, Modifier.weight(1f)) {
                    viewModel.chooseTaskbar(card.layout)
                }
            }
        }
        Text(
            stringResource(R.string.pc_taskbar_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LayoutCardView(card: LayoutCard, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.clip(TILE_SHAPE).selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        shape = TILE_SHAPE,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainer,
        border = selectionBorder(isSelected),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painterResource(card.preview),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = isSelected, onClick = null)
                Text(
                    stringResource(card.title),
                    Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
