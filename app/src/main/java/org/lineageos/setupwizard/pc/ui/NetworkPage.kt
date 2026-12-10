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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.backend.WifiBackend
import org.lineageos.setupwizard.pc.backend.WifiRow

private const val REFRESH_MILLIS = 4000L

/** Wi-Fi networks and the way to join one. The cable counts as connected; a network already known joins with no password. */
@Composable
fun NetworkPage() {
    val context = LocalContext.current
    val hasWifi = remember { WifiBackend.hasWifi(context) }
    var networks by remember { mutableStateOf(emptyList<WifiRow>()) }
    var isOnline by remember { mutableStateOf(false) }
    var isEthernet by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(true) }
    var chosen by remember { mutableStateOf<WifiRow?>(null) }
    var isConnecting by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        WifiBackend.turnOn(context)
        while (true) {
            withContext(Dispatchers.Default) { WifiBackend.scan(context) }
            delay(1500)
            networks = withContext(Dispatchers.Default) { runCatching { WifiBackend.readNetworks(context) }.getOrDefault(emptyList()) }
            isOnline = WifiBackend.isOnline(context)
            isEthernet = WifiBackend.isEthernet(context)
            isSearching = false
            delay(REFRESH_MILLIS)
        }
    }
    val join = { row: WifiRow, password: String ->
        isConnecting = true
        hasFailed = false
        WifiBackend.connect(context, row, password) { ok ->
            isConnecting = false
            hasFailed = !ok
            if (ok) chosen = null
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ConnectionBanner(isOnline, isEthernet)
        if (!hasWifi) {
            Text(stringResource(R.string.pc_network_no_wifi), style = MaterialTheme.typography.bodyLarge)
        }
        if (hasWifi && isSearching) SearchingRow()
        if (hasFailed) {
            Text(stringResource(R.string.pc_network_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(networks, key = { it.ssid }) { row ->
                NetworkRow(
                    row = row,
                    isChosen = chosen?.ssid == row.ssid,
                    isConnecting = isConnecting,
                    onChoose = {
                        chosen = row.takeIf(::needsPassword)
                        if (chosen == null) join(row, "")
                    },
                    onJoin = { password -> join(row, password) },
                    onCancel = { chosen = null },
                )
            }
        }
        Text(stringResource(R.string.pc_network_skip_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun needsPassword(row: WifiRow): Boolean =
    row.security.isPasswordNeeded && !row.isSaved && !row.isConnected

@Composable
private fun ConnectionBanner(isOnline: Boolean, isEthernet: Boolean) {
    val icon = if (isEthernet) Icons.Outlined.Cable else if (isOnline) Icons.Outlined.Wifi else Icons.Outlined.WifiOff
    val text =
        when {
            isEthernet -> R.string.pc_network_cable
            isOnline -> R.string.pc_network_online
            else -> R.string.pc_network_offline
        }
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, size = 40.dp, isStrong = isOnline)
        Text(stringResource(text), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
    }
}

@Composable
private fun SearchingRow() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(stringResource(R.string.pc_network_searching), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NetworkRow(
    row: WifiRow,
    isChosen: Boolean,
    isConnecting: Boolean,
    onChoose: () -> Unit,
    onJoin: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val status =
        when {
            row.isConnected -> stringResource(R.string.pc_network_connected)
            row.isSaved -> stringResource(R.string.pc_network_saved)
            !row.security.isSupported -> stringResource(R.string.pc_network_unsupported)
            else -> null
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceRow(
            title = row.ssid,
            summary = status,
            isSelected = row.isConnected || isChosen,
            onClick = { if (row.security.isSupported) onChoose() },
            trailing = {
                if (row.security.isPasswordNeeded) Icon(Icons.Outlined.Lock, null, Modifier.size(18.dp))
                Icon(Icons.Outlined.Wifi, null, Modifier.size(20.dp))
            },
        )
        if (isChosen) PasswordForm(isConnecting, onJoin, onCancel)
    }
}

@Composable
private fun PasswordForm(isConnecting: Boolean, onJoin: (String) -> Unit, onCancel: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var isShown by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.weight(1f).focusRequester(focus),
            label = { Text(stringResource(R.string.pc_network_password)) },
            singleLine = true,
            visualTransformation = if (isShown) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (password.isNotEmpty()) onJoin(password) }),
            trailingIcon = {
                IconButton(onClick = { isShown = !isShown }) {
                    Icon(if (isShown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                }
            },
        )
        TextButton(onClick = onCancel) { Text(stringResource(R.string.pc_setup_cancel)) }
        Button(onClick = { onJoin(password) }, enabled = password.isNotEmpty() && !isConnecting) {
            Text(stringResource(R.string.pc_network_connect))
        }
    }
}
