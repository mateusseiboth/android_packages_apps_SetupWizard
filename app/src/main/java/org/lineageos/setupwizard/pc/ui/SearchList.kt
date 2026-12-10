/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp

/** What a searchable list needs to show a row: how to name it, and what to do with the one chosen. */
class RowSpec<T>(
    val key: (T) -> Any,
    val title: (T) -> String,
    val summary: (T) -> String? = { null },
    val isSelected: (T) -> Boolean,
)

/** A page body that scrolls when its content is taller than the card. */
@Composable
fun PageColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

/** A search field over a list. The list opens on the selected row; the field has the cursor. */
@Composable
fun <T> SearchList(
    items: List<T>,
    spec: RowSpec<T>,
    searchHint: String,
    emptyText: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    // LazyColumn throws on a repeated key: a list with the same item twice crashed the wizard at every start.
    val shown = remember(items, query) { items.distinctBy(spec.key).filter { matches(spec, it, query) } }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(items) {
        val selected = items.indexOfFirst(spec.isSelected)
        if (selected > 0) listState.scrollToItem(selected)
    }
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            placeholder = { Text(searchHint) },
            singleLine = true,
            shape = PILL_SHAPE,
        )
        if (shown.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = spec.key) { item ->
                ChoiceRow(
                    title = spec.title(item),
                    summary = spec.summary(item),
                    isSelected = spec.isSelected(item),
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

private fun <T> matches(spec: RowSpec<T>, item: T, query: String): Boolean =
    query.isBlank() ||
        spec.title(item).contains(query.trim(), ignoreCase = true) ||
        spec.summary(item)?.contains(query.trim(), ignoreCase = true) == true
