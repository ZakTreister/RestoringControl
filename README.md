# מחזירים שליטה | RestoringControl

<img src="docs/app-thumbnail.svg" width="120" alt="מחזירים שליטה app icon" />

Experimental Android app for Galaxy A26. Daily local-time blocking: 21:30 inclusive until 08:00 exclusive. Phone calls and lock screen exempt. No app internet permission. Accessibility window retrieval is enabled as of v1.2.2; the implementation reads only window package identifiers, not text or child nodes. Android system geocoding may use a network service.

Build: GitHub Actions → Build Night Phone APK → download night-phone-apk and extract nightphone.apk (permanently signed release from v1.2.3). Android SDK 35, Gradle 8.9, JDK 17.

Before enabling accessibility, configure an accessibility shortcut to disable the service in case of problems. Grant phone-state permission, then enable the service. Test incoming/outgoing calls with another person, lock screen, overnight blocking, reboot and morning release. Never call emergency numbers just to test. Blocking fails open if phone state cannot be determined and is suspended during calls. Not tamper-proof: system settings, safe mode, disabling/removing the app and changing clock may bypass it. Not yet device-tested. Versions before v1.2.3 used ephemeral debug signing keys.

## v1.1
Manual 15/30/60 minute blocks apply anywhere, independent of night rules. Home city is optional; blank preserves the existing night block everywhere. Set a Hebrew locality name and grant approximate and background location (Allow all the time). City updates are requested in the background; entry into the matching city triggers night blocking immediately after detection, and exit releases night blocking once detected (unless a manual block remains). Originally unknown or stale (>20 min) location failed open; this is superseded by v1.2.4. Android can throttle location and geocoding; city names and borders are approximate. No location history or coordinates are persisted or sent to a NightPhone server. Debug signing keys may change across builds; uninstall first if Android rejects the update. Not device-tested.

## v1.2
Compact RTL dashboard with three timer buttons in one row, inline city field and save action (empty restores all-city night blocking), two-by-two permission controls, diagnostics and a separate help dialog. Native Android UI with React-inspired card styling; scroll fallback for large fonts, keyboard and small/landscape screens. New adaptive shield/lock launcher icon and matching blocking screen. Blocking logic and package ID unchanged. Verify physical layout on the Galaxy A26.

## v1.2.1
Dialer handoff: on tapping the dialer button while blocked, move to HOME behind the overlay and relaunch the default dialer (launcher event or bounded timeout). The overlay remains until the phone app is observed or an active call is detected. Failed launches allow retry rather than unlocking other apps. No screen-content permission added. Device regression: test from HOME, from a non-phone app with a previous dialer task, and with the dialer already open; return to HOME and verify blocking resumes. Test incoming/outgoing calls and schedule expiration during the transition. Galaxy A26 device verification pending.

## v1.2.2
Replaces HOME handoff with direct foreground-window detection using AccessibilityService.getWindows(), refreshed on window events and the existing one-second tick. The accessibility overlay is excluded by filtering application windows; PiP is not a foreground candidate. A dialer-only interactive application window set exempts the dialer. Mixed or unknown application windows remain blocked; real calls and lock screen remain exempt. No stale package-event fallback. Dialer button only launches the dialer if it is not already exempt. Android requires canRetrieveWindowContent and flagRetrieveInteractiveWindows for window retrieval; this expands the capability, but implementation uses only the root package identifier (not text, children, screenshots, or stored window history). Re-enable accessibility if required after update. Physical Samsung testing still required.

## v1.2.3 — permanent signing
All distributed APKs are now signed using a single private PKCS12 key, supplied only through GitHub Actions repository secrets. CI refuses to publish an APK if signing configuration is missing. The package ID remains unchanged and versionCode increases to 6.

One-time owner setup (Linux, macOS or WSL with GitHub CLI, JDK 17 and OpenSSL):

```sh
gh auth login
git clone https://github.com/ZakTreister/RestoringControl.git
cd RestoringControl
bash scripts/setup-signing.sh
gh workflow run build-apk.yml --repo ZakTreister/RestoringControl --ref main
```

The script generates a private key and random password under `~/.nightphone-signing/` and uploads their values as `NIGHTPHONE_KEYSTORE_B64` and `NIGHTPHONE_KEYSTORE_PASSWORD` without printing them. Keep an encrypted backup of BOTH files. Do not commit them, attach them to issues, or rotate them to fix a build. If a secret upload is interrupted, restore the missing secret from the original local backup, never regenerate the key. The script refuses automatic overwrites when secrets already exist. Repository settings: Actions secrets. The APK signing step verifies its signature and prints only public certificate information. Compare SHA-256 signing certificate fingerprints across releases.

Migration: uninstall the old debug-signed app once, install the first permanently signed APK, then reconfigure city and permissions. Future releases with the same key and package ID can update in place with increasing versionCode. Android can still require reauthorization of accessibility or installation depending on device policy. This does not bypass Play Protect or Auto Blocker.

## v1.2.4 — location loss protection
During night hours (21:30–08:00), a configured home city only exempts a device when a different locality is positively identified. Disabled location, missing location permission, absent/stale fixes and unsuccessful geocoding no longer cancel the night block. After location becomes available again, pre-disable cached fixes are rejected until a new fix arrives. Turning location off outside the city also causes a night block until another city is confirmed. Daytime and manual timer rules, lock-screen and call exceptions, and permanent signing configuration remain unchanged. Test on A26: while blocked at home, lock screen, switch off location, unlock, verify block persists; switch location on, verify block persists at home; verify normal exemption after a fresh fix outside home and release at 08:00. Actual device tests pending.

## v1.2.5 — latched night session
Location controls only the start of nightly blocking. Once triggered (including unknown location), the session persists until the next scheduled 08:00, regardless of later city, location availability or service restart. It stores a fixed morning deadline and uses elapsed realtime on the same boot; after reboot the wall deadline is used. Calls, dialer and lock-screen exceptions remain temporary, not session cancellation. Android user control over accessibility, app removal, safe mode and clock changes across reboot means this is not tamper-proof. No change to signing keys. Test physical device and reboots.
