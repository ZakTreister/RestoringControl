# טלפון לילה | NightPhone
Experimental Android app for Galaxy A26. Daily local-time blocking: 21:30 inclusive until 08:00 exclusive. Phone calls and lock screen exempt. No internet permission or screen-content access.

Build: GitHub Actions → Build Night Phone APK → download night-phone-apk and extract the signed debug APK. Android SDK 35, Gradle 8.9, JDK 17.

Before enabling accessibility, configure an accessibility shortcut to disable the service in case of problems. Grant phone-state permission, then enable the service. Test incoming/outgoing calls with another person, lock screen, overnight blocking, reboot and morning release. Never call emergency numbers just to test. Blocking fails open if phone state cannot be determined and is suspended during calls. Not tamper-proof: system settings, safe mode, disabling/removing the app and changing clock may bypass it. Not yet device-tested. Debug signing keys may differ between builds.
