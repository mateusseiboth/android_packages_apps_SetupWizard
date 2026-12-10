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
matter on a PC between them (restore from a backup, device specific pages, biometrics, screen lock).

Pages: welcome and language, keyboard layout (with a test field), network, time zone and clock (24-hour switch and
"Hardware clock in local time" for a dual boot with Windows, the property `persist.sys.pc.rtc_local`), your name
(the name PcLogin shows, set with `UserManager.setUserName`), taskbar (single bar, two bars, classic with live
previews; `pc_single_bar` and `pc_classic_bar` as in Settings), appearance (light, dark or automatic, and an accent
color as the Wallpaper & style preset), privacy (location and diagnostics, the same consents as before),
accessibility (Ctrl+Alt+Z) and ready. The Taskbar page's previews are the ones of Settings (`pc_bar_preview_*`),
copied as `pc_setup_bar_preview_*`.

- **Google apps edition**: Google's setup runs first and is not changed; `raw/wizard_script.xml` hands over to
  `pc_phase=gms` (keyboard to Ready, without the pages Google already showed). The Ready page calls
  `SetupWizardUtils.completeProvisioning`, the code `finishSetupWizard` uses to set `device_provisioned` and
  `user_setup_complete`, and goes on to Google's exit step. The Google sign-in is Google's own: the Name page shows
  the account and opens the add-account flow of Google Play services.
- **Live session** (`pc.live=1` on the kernel command line): the setup never shows. `SetupBootReceiver` (boot) and
  `SetupWizardApp` (process start) call `LiveSession.skipSetup`: provisioning flags, setup screens turned off,
  launcher shown. Language is the build's default, the time zone is left alone.
- **Carried settings**: `/data/misc/pc-setup/carry.conf`, written by the installer (`key=value`: `time_zone`,
  `locales`, `keyboard_layouts`, `night_mode`, `time_24h`, `source=live`), is applied when the setup starts, shown as
  "Kept from your live session" on the matching pages and deleted. Bad lines are ignored.
- Build: `app/Android.bp` has the Compose libraries (as PcInstaller); the Gradle file is not updated for Compose.
