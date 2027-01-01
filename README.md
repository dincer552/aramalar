# Aramalar

Aramalar is an Android phone and call-history companion built with Kotlin, Jetpack Compose and Room. It provides a dial pad, recent-call list, contacts, recording library, notes and recording preferences.

## Identity

- Android application ID: `com.dincer.aramalar`
- Store listing: `aramalar`
- GitHub: https://github.com/dincer552/aramalar
- Release APK asset: `aramalar.apk`
- Signing profile: `aramalar` (isolated from every other app)

## Build

Use JDK 17 and Gradle 9.3.1 with Android SDK 36.

```bash
gradle testDebugUnitTest
gradle assembleDebug
gradle -PcentralSigning=true assembleRelease
```

Release builds are unsigned in CI. A GitHub Actions OIDC token is exchanged with the My App Store signer; no JKS file or signing password is stored in this repository. On the first main-branch release, the workflow requests a dedicated `aramalar` key through `/v1/bootstrap`.

## Call recording and privacy

The app stores its local call metadata and audio files in app-private storage. Call-log, contacts, microphone, and phone permissions are requested only for the feature that needs them. Android version, device manufacturer, carrier and default-dialer role can limit what call information or call audio is available. Call recording may record only the microphone input on some devices; two-way call recording is not guaranteed. Use recording features only where lawful and with any required notice or consent.

## My App Store

The app is registered in `dincer552/socialworst` → `app-catalog.json` with package `com.dincer.aramalar` and release asset `aramalar.apk`. The store reads the latest GitHub Release and performs its normal APK update flow.
