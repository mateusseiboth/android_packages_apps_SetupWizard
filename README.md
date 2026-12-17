<!--
SPDX-FileCopyrightText: The LineageOS Project
SPDX-License-Identifier: Apache-2.0
-->

LineageOS SetupWizard
=====================

Build with Android Studio
-------------------------
SetupWizard needs access to the system API, therefore it can't be built only
using the public SDK. You first need to generate the libraries with all the
needed classes. To do this:

 - Place this directory in its usual location in the Android source tree
   (`packages/apps/SetupWizard`), since resources are also read from
   `external/setupcompat` and `external/setupdesign`
 - Build the platform artifacts that provide the non-public classes used by
   the app. At minimum, the jars copied by `pull-system-libs.sh` must exist
   under `out/soong/.intermediates/`
 - Run `./pull-system-libs.sh` from this directory. By default it reads from
   `../../../out` relative to this repository path and will populate
   `system_libs/` with the jars Gradle expects:
   - `framework.jar`
   - `framework-location.jar`
   - `org.lineageos.platform.internal.jar`
   - `PartnerConfig.jar`, `PartnerConfig-kt.jar`
   - `SettingsLib.jar`
   - `setupcompat.jar`, `setupcompat-kt.jar`, `setupcompat-R.jar`
   - `setupdesign.jar`, `setupdesign-kt.jar`, `setupdesign-R.jar`
   - `telephony-common.jar`
   - `zxing-core.jar`
 - If your build output lives somewhere else, pass it explicitly:
   `./pull-system-libs.sh /path/to/out`

You need to do the above once, unless Android Studio can't find some symbol.
In that case, rebuild the relevant platform targets and rerun
`./pull-system-libs.sh`.

Note that the platform libraries are compile-only, so the resulting APK is
meant for development in Android Studio; the installable APK is still built
with Soong.


LineageOS for PCs: first-run setup
----------------------------------
This fork replaces the phone style setup pages on a PC with one Compose window, `pc.PcSetupActivity`, in the
style of GNOME's initial setup (keyboard and mouse first, touch too, light and dark, step marks, Back, Skip and
Next; Alt+Left and Alt+Right work anywhere). The wizard script `raw/pc_wizard_script.xml` runs it in two pieces,
`pc_setup_pre` and `pc_setup_post` (the `pc_phase` extra of the intent), with the LineageOS pages that still
matter on a PC between them (device specific pages, biometrics). Every page has an accessibility button at the
bottom left that opens Accessibility settings.

Pages: welcome and language, accessibility (Ctrl+Alt+Z, right after the language so whoever needs it finds it
first), keyboard layout (with a test field), network, time zone and clock (24-hour switch and
"Hardware clock in local time" for a dual boot with Windows, the property `persist.sys.pc.rtc_local`), your name
(the name PcLogin shows, set with `UserManager.setUserName`), restore from a backup (opens Seedvault over the
setup), screen lock (none, PIN or password typed twice, set with `LockPatternUtils` when the page is left; a lock
already there is left alone), taskbar (single bar, two bars, classic with live previews; `pc_single_bar` and
`pc_classic_bar` as in Settings, written only when the setup ends, from a choice kept in device protected
preferences so a stopped setup process does not lose it), appearance (light, dark or automatic, and an accent
color as the Wallpaper & style preset), privacy (location and diagnostics, the same consents as before) and
ready. The Taskbar page's previews are the ones of Settings (`pc_bar_preview_*`),
copied as `pc_setup_bar_preview_*`.

- **People added later** (Add user on the login screen, Settings > System > Users > Add user, a guest): both
  paths create the user and switch to it, and its first start runs `SetupWizardActivity` like the first person's.
  `SetupWizardUtils.isOwner` is false for them (the device is provisioned), so they get
  `raw/pc_wizard_script_user.xml`: `pc_phase=user_pre` (language, accessibility, keyboard, name), biometrics, then
  `pc_phase=user_post` (restore, screen lock, taskbar, appearance, privacy, Ready). Network, Google apps, time
  zone and hardware clock and the device specific pages are device wide and stay with the first person. The
  language is the person's own (Android keeps the system locales per user). On the Google apps edition Google's
  user script (`raw/wizard_script_user.xml`) hands over to `pc_phase=gms_user`, the same pages in one piece.

- **Google apps edition**: Google's setup runs first and is not changed; `raw/wizard_script.xml` hands over to
  `pc_phase=gms` (accessibility, keyboard, time, name, taskbar, appearance, privacy and Ready, without the pages
  Google already showed). The Ready page calls
  `SetupWizardUtils.completeProvisioning`, the code `finishSetupWizard` uses to set `device_provisioned` and
  `user_setup_complete`, and goes on to Google's exit step. The Google sign-in is Google's own: the Name page shows
  the account and opens the add-account flow of Google Play services.
- **Google apps page** (after the network, microG edition only): offers the `google-apps` add-on. It shows when
  the first of the edition folders pc-installd reads (`product/etc/pc-addons/google-apps`, `Phonesky`, `GmsCore`) is
  microG's GmsCore, PcInstaller has the install screen, and PcInstaller does not answer that the add-on is installed
  or pending. Install opens PcInstaller (`INSTALL_ADDON`, extra `name=google-apps`) for a result: OK says the apps
  are ready after the restart; a cancel with the `error` extra (`offline`, `no_room`, other) says what to do. Without
  internet Install waits. Skip goes on and nothing asks again. The names of the contract are in
  `pc/backend/GoogleAppsBackend.kt` (`PcInstallerContract`); `STATUS_SOURCE` picks the status query (ordered
  broadcast `ADDON_STATUS` or the provider call `content://org.lineageos.pcinstaller.addons`, method `status`).
- **Live session** (`pc.live=1` on the kernel command line): the setup never shows. `SetupBootReceiver` (boot) and
  `SetupWizardApp` (process start) call `LiveSession.skipSetup`: provisioning flags, setup screens turned off,
  launcher shown. Language is the build's default, the time zone is left alone.
- **Carried settings**: `/data/misc/pc-setup/carry.conf`, written by the installer (`key=value`: `time_zone`,
  `locales`, `keyboard_layouts`, `night_mode`, `time_24h`, `source=live`), is applied when the setup starts, shown as
  "Kept from your live session" on the matching pages and deleted. Bad lines are ignored.
- Build: `app/Android.bp` has the Compose libraries (as PcInstaller); the Gradle file is not updated for Compose.
