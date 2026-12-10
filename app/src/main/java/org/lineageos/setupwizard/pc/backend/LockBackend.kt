/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.content.Context
import android.os.UserHandle
import com.android.internal.widget.LockPatternUtils
import com.android.internal.widget.LockscreenCredential

/** The screen locks the PC setup offers. A pattern needs a touch screen: it stays in Settings. */
enum class LockKind(val minLength: Int) {
    NONE(0),
    PIN(4),
    PASSWORD(4),
}

/** What the person typed for a lock, and why it cannot be set as it is. */
enum class LockProblem {
    TOO_SHORT,
    NOT_DIGITS,
    MISMATCH,
}

/**
 * The screen lock of the person setting up, set as Settings sets it: the setup runs with the
 * system uid, which the lock settings service asks for. It replaced Settings' own lock pages, whose
 * layout is not the PC setup's.
 */
class LockBackend(context: Context) {

    private val utils = LockPatternUtils(context)
    private val userId = UserHandle.myUserId()

    /** Whether a lock is already set (by Settings, or by this setup before the app restarted). */
    fun isSecure(): Boolean = utils.isSecure(userId)

    /**
     * Sets [kind] with [entry], replacing [previous]: the lock this setup set before, or none. False
     * when the lock settings service refuses it.
     */
    fun save(kind: LockKind, entry: String, previous: Pair<LockKind, String>?): Boolean {
        val saved = previous?.let { (oldKind, oldEntry) -> credentialOf(oldKind, oldEntry) }
        return runCatching {
                utils.setLockCredential(credentialOf(kind, entry), saved ?: LockscreenCredential.createNone(), userId)
            }
            .getOrDefault(false)
    }

    private fun credentialOf(kind: LockKind, entry: String): LockscreenCredential =
        when (kind) {
            LockKind.NONE -> LockscreenCredential.createNone()
            LockKind.PIN -> LockscreenCredential.createPin(entry)
            LockKind.PASSWORD -> LockscreenCredential.createPassword(entry)
        }

    companion object {
        /** Why [entry] and [confirm] cannot be the [kind] lock, or null when they can. */
        fun problemOf(kind: LockKind, entry: String, confirm: String): LockProblem? =
            when {
                kind == LockKind.NONE -> null
                entry.length < kind.minLength -> LockProblem.TOO_SHORT
                kind == LockKind.PIN && !entry.all(Char::isDigit) -> LockProblem.NOT_DIGITS
                entry != confirm -> LockProblem.MISMATCH
                else -> null
            }
    }
}
