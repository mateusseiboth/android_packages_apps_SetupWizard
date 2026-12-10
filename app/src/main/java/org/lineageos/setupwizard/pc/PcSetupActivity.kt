/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModelProvider
import com.google.android.setupcompat.util.ResultCodes.RESULT_SKIP
import com.google.android.setupcompat.util.WizardManagerHelper
import com.google.android.setupdesign.util.ThemeHelper
import org.lineageos.setupwizard.EXTRA_USE_EXPRESSIVE_STYLE
import org.lineageos.setupwizard.LOGV
import org.lineageos.setupwizard.pc.ui.PcSetupApp
import org.lineageos.setupwizard.pc.ui.PcSetupTheme

/**
 * The PC setup: one window with the pages of the current [PcPhase], run by the wizard script like
 * the classic pages (the script says the phase in the `pc_phase` extra of its intent). It sends
 * the wizard manager its next step the way the classic pages do, so the LineageOS pages around it
 * and Google's setup on the Google apps edition keep working.
 */
class PcSetupActivity : ComponentActivity() {

    private val viewModel by lazy { ViewModelProvider(this)[PcSetupViewModel::class.java] }

    private val nextStepLauncher = registerForActivityResult(StartActivityForResult()) { onNextStepResult(it.resultCode) }

    private val backCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = viewModel.back()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val phase = PcPhase.of(intent.getStringExtra(PcPhase.EXTRA))
        if (LOGV) Log.v(TAG, "onCreate phase=$phase")
        viewModel.start(phase, CarryApplier.findCarried(this))
        onBackPressedDispatcher.addCallback(this, backCallback)
        setContent {
            PcSetupTheme {
                PcSetupApp(viewModel, this@PcSetupActivity)
                LaunchedEffect(viewModel.isFinished) { if (viewModel.isFinished) handOver() }
                LaunchedEffect(viewModel.isBackRequested) { if (viewModel.isBackRequested) leave() }
            }
        }
    }

    /** The next step of the wizard script. The Ready page has already set the device up: nothing stays behind it. */
    private fun handOver() {
        val isLastPiece = viewModel.phase.pages.last() == PcPage.READY
        val next = decorate(WizardManagerHelper.getNextIntent(intent, if (isLastPiece) RESULT_SKIP else RESULT_OK))
        if (isLastPiece) {
            startActivity(next)
            finishAffinity()
            return
        }
        nextStepLauncher.launch(next)
    }

    private fun decorate(next: Intent): Intent =
        next
            .putExtra(WizardManagerHelper.EXTRA_IS_FIRST_RUN, true)
            .putExtra(WizardManagerHelper.EXTRA_IS_SETUP_FLOW, true)
            .putExtra(WizardManagerHelper.EXTRA_THEME, ThemeHelper.THEME_GLIF_EXPRESSIVE)
            .putExtra(EXTRA_USE_EXPRESSIVE_STYLE, true)

    /** Back from the step after this piece: the page it came from is still here. */
    private fun onNextStepResult(resultCode: Int) {
        if (resultCode == RESULT_CANCELED) viewModel.resume()
    }

    /** Back on the first page of a later piece: the step before it comes back. */
    private fun leave() {
        setResult(RESULT_CANCELED)
        finish()
    }

    // The activity handles uiMode in the manifest, so a switch of light and dark does not recreate
    // it and the window's bar icons are set by hand, as the other PC apps do.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isNight = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val light =
            WindowInsetsController.APPEARANCE_LIGHT_CAPTION_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (isNight) 0 else light, light)
    }

    private companion object {
        const val TAG = "PcSetupActivity"
    }
}
