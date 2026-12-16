/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.setupwizard.pc.ui

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lineageos.setupwizard.R
import org.lineageos.setupwizard.pc.PcPage
import org.lineageos.setupwizard.pc.PcSetupViewModel

/** What a page shows on its left: its icon, title and the line under it. */
private data class Hero(val icon: ImageVector, val title: Int, val subtitle: Int)

private val HEROES: Map<PcPage, Hero> =
    mapOf(
        PcPage.WELCOME to Hero(Icons.Outlined.Language, R.string.pc_welcome_title, R.string.pc_welcome_subtitle),
        PcPage.KEYBOARD to Hero(Icons.Outlined.Keyboard, R.string.pc_keyboard_title, R.string.pc_keyboard_subtitle),
        PcPage.NETWORK to Hero(Icons.Outlined.Wifi, R.string.pc_network_title, R.string.pc_network_subtitle),
        PcPage.GOOGLE_APPS to Hero(Icons.Outlined.Apps, R.string.pc_google_title, R.string.pc_google_subtitle),
        PcPage.TIME to Hero(Icons.Outlined.Schedule, R.string.pc_time_title, R.string.pc_time_subtitle),
        PcPage.NAME to Hero(Icons.Outlined.Person, R.string.pc_name_title, R.string.pc_name_subtitle),
        PcPage.RESTORE to Hero(Icons.Outlined.Restore, R.string.pc_restore_title, R.string.pc_restore_subtitle),
        PcPage.SCREEN_LOCK to Hero(Icons.Outlined.Lock, R.string.pc_lock_title, R.string.pc_lock_subtitle),
        PcPage.TASKBAR to Hero(Icons.Outlined.Dock, R.string.pc_taskbar_title, R.string.pc_taskbar_subtitle),
        PcPage.APPEARANCE to Hero(Icons.Outlined.Palette, R.string.pc_appearance_title, R.string.pc_appearance_subtitle),
        PcPage.PRIVACY to Hero(Icons.Outlined.PrivacyTip, R.string.pc_privacy_title, R.string.pc_privacy_subtitle),
        PcPage.ACCESSIBILITY to
            Hero(Icons.Outlined.AccessibilityNew, R.string.pc_access_title, R.string.pc_access_subtitle),
        PcPage.READY to Hero(Icons.Outlined.RocketLaunch, R.string.pc_ready_title, R.string.pc_ready_subtitle),
    )

private typealias PageContent = @Composable (PcSetupViewModel, Activity) -> Unit

private fun page(content: PageContent): PageContent = content

private val PAGES: Map<PcPage, PageContent> =
    mapOf(
        PcPage.WELCOME to page { vm, _ -> WelcomePage(vm) },
        PcPage.KEYBOARD to page { vm, _ -> KeyboardPage(vm) },
        PcPage.NETWORK to page { _, _ -> NetworkPage() },
        PcPage.GOOGLE_APPS to page { vm, _ -> GoogleAppsPage(vm) },
        PcPage.TIME to page { vm, _ -> TimePage(vm) },
        PcPage.NAME to page { vm, activity -> NamePage(vm, activity) },
        PcPage.RESTORE to page { _, activity -> RestorePage(activity) },
        PcPage.SCREEN_LOCK to page { vm, _ -> LockPage(vm) },
        PcPage.TASKBAR to page { vm, _ -> TaskbarPage(vm) },
        PcPage.APPEARANCE to page { vm, _ -> AppearancePage(vm) },
        PcPage.PRIVACY to page { vm, _ -> PrivacyPage(vm) },
        PcPage.ACCESSIBILITY to page { _, activity -> AccessibilityPage(activity) },
        PcPage.READY to page { vm, _ -> ReadyPage(vm) },
    )

private val WIDE_LAYOUT = 840.dp

/** The setup window: a card on the window color, the page's hero on its left and its content on the right. */
@Composable
fun PcSetupApp(viewModel: PcSetupViewModel, activity: Activity) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.surfaceContainer) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            val isWide = maxWidth >= WIDE_LAYOUT
            Surface(
                Modifier.widthIn(max = 1120.dp).heightIn(max = 760.dp).fillMaxSize(),
                shape = CARD_SHAPE,
                color = colors.surface,
                shadowElevation = 2.dp,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = viewModel.page,
                            transitionSpec = { slideSpec(viewModel.direction) },
                            label = "page",
                        ) { page ->
                            PageLayout(page, isWide, viewModel, activity)
                        }
                    }
                    Footer(viewModel, activity)
                }
            }
        }
    }
}

private fun slideSpec(direction: Int) =
    (slideInHorizontally(tween(320)) { it / 8 * direction } + fadeIn(tween(320))) togetherWith
        (slideOutHorizontally(tween(240)) { -it / 8 * direction } + fadeOut(tween(160)))

@Composable
private fun PageLayout(page: PcPage, isWide: Boolean, viewModel: PcSetupViewModel, activity: Activity) {
    val hero = HEROES.getValue(page)
    val content = PAGES.getValue(page)
    val isKept = page in viewModel.keptPages
    if (isWide) {
        Row(Modifier.fillMaxSize()) {
            HeroPanel(hero, isKept, viewModel, Modifier.width(380.dp).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight().padding(32.dp)) { content(viewModel, activity) }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            HeroPanel(hero, isKept, viewModel, Modifier.fillMaxWidth(), isCompact = true)
            Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp)) { content(viewModel, activity) }
        }
    }
}

@Composable
private fun HeroPanel(
    hero: Hero,
    isKept: Boolean,
    viewModel: PcSetupViewModel,
    modifier: Modifier,
    isCompact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .padding(12.dp)
            .clip(CARD_SHAPE)
            .background(colors.primaryContainer)
            .verticalScroll(rememberScrollState())
            .padding(if (isCompact) 20.dp else 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconTile(hero.icon, size = if (isCompact) 48.dp else 80.dp, isStrong = true)
        Text(
            stringResource(R.string.pc_setup_step, viewModel.stepNumber, viewModel.phase.total),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onPrimaryContainer.copy(alpha = 0.7f),
        )
        Text(
            stringResource(hero.title),
            style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onPrimaryContainer,
        )
        Text(
            stringResource(hero.subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onPrimaryContainer,
        )
        if (isKept) KeptChip()
    }
}

@Composable
private fun Footer(viewModel: PcSetupViewModel, activity: Activity) {
    val page = viewModel.page
    val nextFocus = remember { FocusRequester() }
    // Pages with a text field keep the cursor there; on the others Enter goes to the next page.
    LaunchedEffect(page) { if (!page.hasTextInput) runCatching { nextFocus.requestFocus() } }
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .onPreviewKeyEvent { handleKey(it, viewModel) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccessibilityButton(activity)
        BackButton(viewModel)
        StepDots(viewModel, Modifier.weight(1f))
        if (page.isSkippable) TextButton(onClick = viewModel::skip) { Text(stringResource(R.string.skip)) }
        NextButton(viewModel, Modifier.focusRequester(nextFocus))
    }
}

/** Accessibility settings, on every page: someone who needs them cannot be asked to find a page first. */
@Composable
private fun AccessibilityButton(activity: Activity) {
    IconButton(onClick = { openAccessibilitySettings(activity) }) {
        Icon(Icons.Outlined.AccessibilityNew, stringResource(R.string.pc_access_open))
    }
}

@Composable
private fun BackButton(viewModel: PcSetupViewModel) {
    if (viewModel.index == 0) return Spacer(Modifier.width(1.dp))
    TextButton(onClick = viewModel::back) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.padding(end = 8.dp))
        Text(stringResource(R.string.pc_setup_back))
    }
}

@Composable
private fun NextButton(viewModel: PcSetupViewModel, modifier: Modifier) {
    val isLast = viewModel.page == PcPage.READY
    Button(onClick = viewModel::advance, modifier = modifier) {
        Text(stringResource(if (isLast) R.string.pc_setup_start else R.string.next))
        if (!isLast) Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.padding(start = 8.dp))
    }
}

/** Alt+Right goes on and Alt+Left goes back, from anywhere in the window. */
private fun handleKey(event: KeyEvent, viewModel: PcSetupViewModel): Boolean {
    if (event.type != KeyEventType.KeyDown || !event.isAltPressed) return false
    return when (event.key) {
        Key.DirectionRight -> true.also { viewModel.advance() }
        Key.DirectionLeft -> true.also { viewModel.back() }
        else -> false
    }
}

/** One mark per step: the current one is long, the ones done are filled, the others outlined. */
@Composable
private fun StepDots(viewModel: PcSetupViewModel, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        (1..viewModel.phase.total).forEach { step ->
            val current = viewModel.stepNumber
            val color =
                when {
                    step == current -> colors.primary
                    step < current -> colors.primary.copy(alpha = 0.45f)
                    else -> colors.outlineVariant
                }
            Box(Modifier.width(if (step == current) 24.dp else 8.dp).height(8.dp).clip(PILL_SHAPE).background(color))
        }
    }
}
