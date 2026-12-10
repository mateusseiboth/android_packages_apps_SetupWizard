/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.hardware.input.InputManager
import android.os.UserHandle
import android.view.InputDevice
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype

/** One physical keyboard layout, as Settings > Physical keyboard lists it (Japanese OADG109A included). */
data class LayoutRow(val descriptor: String, val label: String)

/**
 * Physical keyboard layouts. Android keeps the choice per keyboard, input method and subtype, so
 * the choice is written for every physical keyboard that is connected, the way Settings writes it
 * for one.
 */
object KeyboardBackend {

    private val userId: Int = UserHandle.myUserId()

    fun findLayouts(context: Context): List<LayoutRow> =
        context
            .getSystemService(InputManager::class.java)
            .keyboardLayouts
            .map { LayoutRow(it.descriptor, it.label.toString()) }
            .sortedBy { it.label }

    /** The layout the first physical keyboard uses now, or null when none is connected. */
    fun readCurrentDescriptor(context: Context): String? {
        val keyboard = findKeyboards(context).firstOrNull() ?: return null
        val input = context.getSystemService(InputManager::class.java)
        val ime = findInputMethod(context) ?: return null
        return runCatching {
                input
                    .getKeyboardLayoutForInputDevice(keyboard.identifier, userId, ime, findSubtype(context))
                    .layoutDescriptor
            }
            .getOrNull()
    }

    fun hasKeyboard(context: Context): Boolean = findKeyboards(context).isNotEmpty()

    fun saveLayout(context: Context, descriptor: String) {
        val input = context.getSystemService(InputManager::class.java)
        val ime = findInputMethod(context) ?: return
        val subtype = findSubtype(context)
        findKeyboards(context).forEach {
            runCatching {
                input.setKeyboardLayoutForInputDevice(it.identifier, userId, ime, subtype, descriptor)
            }
        }
    }

    /** Applies the layouts carried from the live session: the first one that exists is used. */
    fun saveFirstKnownLayout(context: Context, descriptors: List<String>) {
        val known = findLayouts(context).map { it.descriptor }.toSet()
        descriptors.firstOrNull { it in known }?.let { saveLayout(context, it) }
    }

    private fun findKeyboards(context: Context): List<InputDevice> =
        InputDevice.getDeviceIds().toList()
            .mapNotNull { InputDevice.getDevice(it) }
            .filter { it.isFullKeyboard && !it.isVirtual }

    private fun findInputMethod(context: Context): InputMethodInfo? =
        context
            .getSystemService(InputMethodManager::class.java)
            .getCurrentInputMethodInfoAsUser(UserHandle.of(userId))

    private fun findSubtype(context: Context): InputMethodSubtype? =
        context.getSystemService(InputMethodManager::class.java).currentInputMethodSubtype
}
