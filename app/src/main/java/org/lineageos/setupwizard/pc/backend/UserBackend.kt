/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.backend

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.os.UserHandle
import android.os.UserManager

/**
 * The name the login screen shows for this person: the user's name in UserManager, the same one
 * PcLogin lists. Android has no separate sign-in name, so there is one field.
 */
object UserBackend {

    private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    private const val MAX_NAME_LENGTH = 100

    fun readName(context: Context): String =
        context.getSystemService(UserManager::class.java).userName.orEmpty()

    fun saveName(context: Context, name: String) {
        val trimmed = name.trim().take(MAX_NAME_LENGTH)
        if (trimmed.isEmpty()) return
        context
            .getSystemService(UserManager::class.java)
            .setUserName(UserHandle.myUserId(), trimmed)
    }

    fun findGoogleAccount(context: Context): Account? =
        context
            .getSystemService(AccountManager::class.java)
            .getAccountsByType(GOOGLE_ACCOUNT_TYPE)
            .firstOrNull()

    /**
     * Google's own sign-in: the add-account flow of Google Play services, the one Google's setup
     * runs. [onDone] runs when it ends, signed in or not.
     */
    fun startGoogleSignIn(activity: Activity, onDone: () -> Unit) {
        activity
            .getSystemService(AccountManager::class.java)
            .addAccount(GOOGLE_ACCOUNT_TYPE, null, null, null, activity, { onDone() }, null)
    }
}
