/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import org.lineageos.setupwizard.pc.CarryApplier
import org.lineageos.setupwizard.pc.LiveSession

/**
 * Runs at every start, before the setup has a screen: the live session skips the setup here, and
 * the first start of an installed system puts the live session's carried settings in place. The
 * Google edition's setup is another package's screen, so this is what runs ahead of it. Turns
 * itself off once the setup is over.
 */
class SetupBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (LiveSession.skipSetup(context)) return
        if (!isHeadlessSystemUser(context)) CarryApplier.applyAndDelete(context)
        if (isSetupOver(context)) LiveSession.disableReceiver(context, SetupBootReceiver::class.java)
    }

    // The headless system user is no person: the first user is the one who sets the device up.
    private fun isHeadlessSystemUser(context: Context): Boolean =
        UserManager.isHeadlessSystemUserMode() && UserHandle.myUserId() == UserHandle.USER_SYSTEM

    private fun isSetupOver(context: Context): Boolean =
        Settings.Secure.getInt(context.contentResolver, Settings.Secure.USER_SETUP_COMPLETE, 0) != 0
}
