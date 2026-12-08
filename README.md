# CardLens

A native Android app for scanning business cards, organizing contacts, and preparing follow-ups. The app uses Kotlin, Jetpack Compose, and Room. Local demo mode works without backend credentials.

## Run locally

Open this repository in Android Studio, install Android SDK 37 as specified in Gradle, and run the debug app on Android 8.0 (API 26) or newer. Run `./gradlew :app:assembleDebug` to build a debug APK and `./gradlew :app:testDebugUnitTest` for unit tests.

For sign-in, sync, and optional backend-assisted text parsing and follow-up generation, see [Supabase setup](docs/supabase-setup.md). Keep release signing files and local credentials outside version control.
