/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcSetupViewModel
import org.lineageos.setupwizard.pc.backend.LockKind
import org.lineageos.setupwizard.pc.backend.LockProblem

private val KIND_TITLES =
    mapOf(
        LockKind.NONE to R.string.pc_lock_none,
        LockKind.PIN to R.string.pc_lock_pin,
        LockKind.PASSWORD to R.string.pc_lock_password,
    )

private val ENTRY_LABELS = mapOf(LockKind.PIN to R.string.pc_lock_entry_pin, LockKind.PASSWORD to R.string.pc_lock_entry_password)

private val KEYBOARDS = mapOf(LockKind.PIN to KeyboardType.NumberPassword, LockKind.PASSWORD to KeyboardType.Password)

private val PROBLEMS =
    mapOf(
        LockProblem.TOO_SHORT to R.string.pc_lock_problem_short,
        LockProblem.NOT_DIGITS to R.string.pc_lock_problem_digits,
        LockProblem.MISMATCH to R.string.pc_lock_problem_mismatch,
    )

/**
 * The screen lock, in the setup's card: none, a PIN or a password, typed twice. It is set when the
 * page is left (Next); Skip leaves the PC without one. A lock that is already there is left alone.
 */
@Composable
fun LockPage(viewModel: PcSetupViewModel) {
    PageColumn {
        if (viewModel.isLockSetBefore) {
            Text(stringResource(R.string.pc_lock_already_set), style = MaterialTheme.typography.bodyLarge)
            return@PageColumn
        }
        LockKind.entries.forEach { kind ->
            ChoiceRow(
                title = stringResource(KIND_TITLES.getValue(kind)),
                isSelected = viewModel.lockKind == kind,
                onClick = { viewModel.chooseLockKind(kind) },
            )
        }
        if (viewModel.lockKind != LockKind.NONE) LockFields(viewModel)
        LockMessage(viewModel)
    }
}

@Composable
private fun LockFields(viewModel: PcSetupViewModel) {
    val keyboard = KeyboardOptions(keyboardType = KEYBOARDS.getValue(viewModel.lockKind), imeAction = ImeAction.Next)
    OutlinedTextField(
        value = viewModel.lockEntry,
        onValueChange = viewModel::updateLockEntry,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(ENTRY_LABELS.getValue(viewModel.lockKind))) },
        singleLine = true,
        shape = TILE_SHAPE,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = keyboard,
    )
    OutlinedTextField(
        value = viewModel.lockConfirm,
        onValueChange = viewModel::updateLockConfirm,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.pc_lock_confirm)) },
        singleLine = true,
        shape = TILE_SHAPE,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = keyboard,
    )
}

/** Why Next did not go on: what was typed, or the lock settings refusing it. */
@Composable
private fun LockMessage(viewModel: PcSetupViewModel) {
    val message =
        viewModel.lockProblem?.let { PROBLEMS.getValue(it) }
            ?: R.string.pc_lock_failed.takeIf { viewModel.isLockFailed }
            ?: return
    Text(stringResource(message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}
