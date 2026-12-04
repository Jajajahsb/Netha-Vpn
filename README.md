# NETHA GAMING VPN

Native Kotlin Android VPN client using the official WireGuard tunnel library.

## Features
- Native Android interface (no WebView)
- Import and validate a WireGuard `.conf` profile
- AES-GCM encrypted profile storage using Android Keystore
- Android VPN permission flow
- Connect / disconnect tunnel
- WireGuard received and sent byte counters
- GitHub Actions debug APK build

## Server profile is required
This app does not include a VPN server or credentials. Import a valid WireGuard profile issued by a server you own or a provider you trust. A VPN cannot guarantee lower Free Fire ping; depending on the network route it may improve, leave unchanged, or increase latency. Data counters are not ping measurements.

## Build
Open the repository as a Gradle Android project in AndroidIDE or Android Studio. Requirements: JDK 17, Android SDK 35, Gradle 8.10.2-compatible environment. GitHub Actions builds a debug APK on pushes to main. Download it from the successful workflow run's Artifacts section.

## Device setup
1. Open NETHA GAMING VPN.
2. Import a valid WireGuard `.conf` file.
3. Tap Connect and approve Android's VPN permission.
4. Tap Disconnect when finished.

The profile is encrypted in the app's private storage. It is not uploaded to this repository.

## Project
- Application ID: `com.netha.gamingvpn`
- Minimum Android: 7.0 (API 24)
- Compile / target SDK: 35
- Kotlin JVM target: 17
- WireGuard tunnel library: `com.wireguard.android:tunnel:1.0.20260102`
- WireGuard tunnel library license: Apache-2.0

## Privacy
The app requests Internet access and Android's VPN permission only. It does not request contacts, location, camera, or microphone access. Configuration contents are not written to logs.
