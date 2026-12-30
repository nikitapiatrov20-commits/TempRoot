# TempRoot 0.1 — Universal Device Analyzer

Read-only Android device diagnostics prototype for Android 10–16.

## Included
- Manufacturer, model and device codename
- Android release, API level and security patch date
- Kernel release and supported ABIs
- Heuristic check for common `su` binary locations / test-keys
- Clear warning that root detection is not definitive

## Safety and scope
This project does not contain exploit code, kernel payloads, privilege-escalation routines,
bootloader bypasses, SELinux bypasses, or copied exploit profiles. It only gathers device
metadata for compatibility research.

A CVE must not be marked vulnerable based only on Android version or kernel version.
The future catalog should record authoritative affected components, vendor patch status,
and evidence provenance.

## Build
Requires JDK 17, Android SDK 35 and Gradle 8.9 or compatible wrapper.
From the project root:

```bash
gradle :app:assembleDebug
```

APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions
A workflow can build this project in CI. See `.github/workflows/android.yml`.
