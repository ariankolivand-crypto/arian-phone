# Arian Phone

A native Android dialer starter inspired by Samsung One UI.

## Current implementation
- Native Android dial pad and system call intent.
- Requests Android's default dialer role.
- Reads contacts and recent call log after runtime permission is granted.
- Includes an InCallService declaration as the starting point for default-dialer integration.

## Build
GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch. Open the **Actions** tab, select **Build Arian Phone APK**, and download the `arian-phone-debug-apk` artifact after a successful run.

This is an initial implementation, not a fully tested replacement for Samsung Phone. Full in-call UI, call controls, dual-SIM handling, and device-specific validation remain to be implemented.
