# NetGuard X

Inspect network status, traffic and stored security events using a Kotlin Compose dashboard.

[Download debug builds](https://github.com/YeshwanthRajSelvaraj/netguard-x-android/releases/latest) · Minimum Android API 26

## Build from source

Use JDK 21 and Android Studio with the Android SDK. Set ANDROID_HOME or open the project in Android Studio to configure the SDK. Install the platform requested by Gradle. The first build downloads dependencies.

\`\`\`sh
git clone https://github.com/YeshwanthRajSelvaraj/netguard-x-android.git
cd netguard-x-android
./gradlew assembleDebug testDebugUnitTest
\`\`\`

On Windows use \`gradlew.bat\` in place of \`./gradlew\`. Unit test tasks may report NO-SOURCE in modules without tests.

## Install and check

Connect one test device or start an emulator. With platform-tools on PATH, run

\`\`\`sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
\`\`\`

Open the dashboard, check the current connection and switch to the events screen. Restrict discovery to networks you own or administer.

## Project layout

- [app](app/src/main) contains the manifest, code and resources for \`com.netguardx.app\`.

Release APKs are debug builds for testing. Local builds use your own debug key. Switching signatures may require uninstalling the previous build, which clears local data.
