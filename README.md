# NetGuard X

Inspect local network conditions and explain observed risk indicators using a score and an event log.

[Download debug APKs](https://github.com/YeshwanthRajSelvaraj/netguard-x-android-app/releases/tag/debug-1) &middot; [Build instructions](#build-and-install) &middot; [End-to-end verification](#end-to-end-verification)

## End-to-End Architecture

Traffic counters measure bytes. The score is a heuristic based on observed signals and cannot establish that a network is safe.

```mermaid
flowchart TD
    A["Compose dashboard"] -->|User Input / Trigger| B["NetworkMonitor and TrafficMonitor"]
    B -->|Validation & Processing| C["ThreatDetectionEngine and SecurityScoreEngine"]
    C -->|Persistence / System Output| D["Room events and score display"]
    classDef input fill:#dbeafe,stroke:#2563eb,color:#172554
    classDef core fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef result fill:#ccfbf1,stroke:#0f766e,color:#134e4a
    class A input
    class B,C core
    class D result
```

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


## Build and install

Use JDK 21, Android Studio and an Android SDK. Install the SDK platform listed below, accept its licenses and set ANDROID_HOME. Gradle downloads dependencies on the first build. No API key is required for the default build.

| Module | Application ID | Minimum API | Compile API | Source |
|---|---|---|---|---|
| app | `com.netguardx.app` | 26 | 34 | [Kotlin](app/src/main/java) |

```sh
git clone https://github.com/YeshwanthRajSelvaraj/netguard-x-android-app.git
cd netguard-x-android-app
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use `gradlew.bat` instead of `./gradlew`. Connect one test device or boot an emulator before running adb. Locally generated debug keys can differ from the release key. Uninstalling a mismatched build removes its local data.

## End-to-End Verification

Open the dashboard, inspect network details and compare events after changing your own test connection. Only use discovery on a network you administer. Emulator networking differs from physical Wi-Fi.

### Verification Checklist

Record the Android API level, granted permissions, test inputs, expected result, and observed result. Repeat after restarting the activity to confirm state persistence. Distinguish a denied permission or unavailable sensor from a logic error. Gradle reports `NO-SOURCE` when a module has no unit tests.

Debug builds are provided for local testing and verification.
