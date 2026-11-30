# ExamAIFloating v2.0 — Blue Bubble

Native Android application written in Kotlin.

## Build target
- Android: minSdk 26, compileSdk 35, targetSdk 35
- JDK: 17
- Android Gradle Plugin: 8.7.3
- Kotlin Android plugin: 2.0.21
- Runtime third-party dependencies: none
- Gemini endpoint: `POST https://generativelanguage.googleapis.com/v1beta/interactions`
- Gemini model: `gemini-3.8-flash`
- Authentication: `x-goog-api-key` request header

## Included files
- `settings.gradle.kts`: Gradle project settings.
- `build.gradle.kts`: plugin versions.
- `gradle.properties`: AndroidX and Gradle settings.
- `app/build.gradle.kts`: Android application module.
- `app/src/main/AndroidManifest.xml`: permissions, activity, service.
- `app/src/main/java/com/cancer666/examaifloating/MainActivity.kt`: API-key setup and service controls.
- `app/src/main/java/com/cancer666/examaifloating/FloatingService.kt`: draggable blue bubble, floating panel, Gemini API, Search and Translate.
- `.github/workflows/android.yml`: cloud APK build workflow.

## Build on Android phone with GitHub
1. Download and extract this ZIP on your phone.
2. Create a repository at https://github.com/new.
3. Upload the CONTENTS of the extracted folder to the repository root. Keep `.github/workflows/android.yml` including its folders.
4. Open the repository's Actions tab.
5. Run `Build ExamAIFloating APK`.
6. Download artifact `ExamAIFloating-v2-debug-apk` from the completed workflow.
7. Extract the artifact ZIP and install `app-debug.apk`.

## Build locally
Use JDK 17 and Android SDK Platform 35:
`gradle :app:assembleDebug`

Output:
`app/build/outputs/apk/debug/app-debug.apk`

## First launch
1. Create an API key at https://aistudio.google.com/app/apikey.
2. Open ExamAIFloating and save the key.
3. Grant Display over other apps permission.
4. Tap Run Blue Bubble.
5. Tap the blue AI bubble to open the panel.

## Behavior
- The bubble can be dragged around the screen.
- The panel contains Gemini, Google Search, and Google Translate actions.
- Drafts and the last successful answer are stored in app-private SharedPreferences.
- Gemini requests retry up to three times on connection or server errors.
- A successful response is only reported after a successful HTTP response and non-empty model text.
- API key is kept in app-private preferences and sent in the `x-goog-api-key` header. A production release should move API calls behind a backend so a distributed APK does not expose a user's API key to device inspection.
- Android may stop a non-foreground background service under memory or battery pressure. Reopen the app and start the bubble again if Android stops it.
- No stealth, monitoring evasion, exam-proctor bypass, or false activity reporting is implemented.
