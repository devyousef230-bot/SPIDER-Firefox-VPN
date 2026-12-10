# SPIDER Firefox VPN

A standalone Android **UI prototype** built with Kotlin and Jetpack Compose. It is not based on or dependent on the Flow repository.

## Included
- Home screen with a simulated connect/disconnect control
- Location list with search and favorites
- Sample statistics screen
- Preference toggles and four-tab bottom navigation
- GitHub Actions workflow that builds a debug APK

## Important limitation
This repository currently contains **only a UI demonstration**. It does not implement a VPN engine, Android `VpnService`, proxy, traffic routing, encryption, or privacy/security protection. The connection state, locations, latency, and statistics are local sample data. Do not use this app as a real VPN.

## Build an APK without Android Studio
1. Open the **Actions** tab in this GitHub repository.
2. Select **Android APK**.
3. Run the workflow with **Run workflow** (or push a commit to `main`).
4. Open the completed workflow run and download the `spider-firefox-vpn-debug` artifact.
5. Extract the ZIP to get `app-debug.apk`, then transfer it to your Android phone and install it.

The project uses JDK 17, Gradle 8.11.1, Android Gradle Plugin 8.9.2, Kotlin 2.1.20, and Android SDK 35.

Default application ID: `com.spiderfirefoxvpn.app`.
