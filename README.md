# Arian Phone

A native Android dialer with a clean One UI-inspired layout and a custom blue phone launcher icon.

## Included in this build
- Dial pad with native tel intent handling.
- Default dialer role request through Android RoleManager.
- Contacts list with search, add-contact handoff, tap-to-call and SMS actions.
- Recent call history with type/date, search and long-press actions.
- In-call service integration with a full-screen call notification.
- In-call screen with answer, end, speaker, mute and hold controls.
- Adaptive and legacy launcher icons.

## Build
GitHub Actions builds a debug APK on pushes to main and publishes it as a GitHub Release. Open the latest release to download app-debug.apk.

## Platform notes
- The user must explicitly select Arian Phone as the default phone app to receive Android Telecom in-call callbacks.
- Contacts, call history and notification permissions are requested at runtime.
- Emergency calls remain handled by the system's preloaded dialer.
- Dual-SIM account selection, call recording, automatic call blocking, call backup/restore and on-device Samsung firmware validation are not included in this build.
