# NetGuard X

Inspect local network conditions and explain observed risk indicators using a score and an event log.

[Download debug APKs](https://github.com/YeshwanthRajSelvaraj/android-netguard-x-app/releases/tag/debug-1) &middot; [Architecture](#end-to-end-architecture) &middot; [Tech stack](#tech-stack) &middot; [Build and install](#build-and-install)

## End-to-End Architecture

Traffic counters measure bytes. The score is a heuristic based on observed signals and cannot establish that a network is safe.

```mermaid
flowchart LR
    subgraph UI["Jetpack Compose Dashboard"]
        Dash["Security Score & Network Card"]
        Tools["Pre-Scan / LAN Audit / Events"]
    end
    subgraph Mon["Network Telemetry"]
        NM["NetworkMonitor (ConnectivityManager)"]
        TM["TrafficMonitor (TrafficStats)"]
    end
    subgraph Sec["Analysis & Storage"]
        TDE["ThreatDetectionEngine"]
        SSE["SecurityScoreEngine"]
        Room["Room Security Event DB"]
    end
    NM --> TDE --> SSE --> Dash
    TM --> SSE
    TDE --> Room --> Tools
```

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material 3 |
| **Core APIs & Libraries** | ConnectivityManager, NetworkCapabilities, TrafficStats, Room DB, Heuristic Risk Engine |
| **Build System** | Gradle Kotlin DSL + JDK 21 |

## Annotated UI Walkthrough

Each numbered red circle highlights the interactive component and its role in the end-to-end flow.
| Annotated Screen | Result State |
|---|---|
| ![NetGuardX annotated](docs/NetGuardX-annotated.png) | Verified on Android 14 emulator |

| Step | Component | Behavior |
|---|---|---|
| **1** | Active Network Card | Identifies current transport (Wi-Fi/Cellular), SSID, and validation state. |
| **2** | Security Score | Computes a 0-100 heuristic risk score across Wi-Fi, Internet, DNS, and VPN. |
| **3** | Live Monitor & Audit | Starts background network monitoring or runs a pre-scan / LAN audit. |
| **4** | Module Navigation | Switches across Dashboard, Pre-Scan, Scanner, Devices, Monitor, and Events. |


## Build and Install

Use **JDK 21**, Android Studio, and an Android SDK with the target platform installed. Gradle downloads dependencies automatically on the first build, and no API key is required for the default build.

| Module | Application ID | Minimum API | Compile API | Source |
|---|---|---|---|---|
| `app` | `com.netguardx.app` | 26 | 34 | [Kotlin](app/src/main/java) |

```sh
git clone https://github.com/YeshwanthRajSelvaraj/android-netguard-x-app.git
cd android-netguard-x-app
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `gradlew.bat` instead of `./gradlew`. Connect a physical device or boot an emulator before running `adb`.

## End-to-End Verification

Open the dashboard, inspect network details and compare events after changing your own test connection. Only use discovery on a network you administer. Emulator networking differs from physical Wi-Fi.

### Verification Checklist

- Record the Android API level, granted runtime permissions, test inputs, expected outcome, and observed behavior.
- Restart the activity or process to confirm state persistence where applicable.
- Distinguish denied permissions or unavailable emulator sensors from application logic errors.

Debug builds are provided for local testing and verification.

---

If you find this project useful, please consider giving it a ⭐ star!
