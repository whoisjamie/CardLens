# Release crash investigation

Two crashes were reproduced on a clean Android 16 (API 36) emulator using
the signed, minified release APK. The Play rejection's exact stack trace was
not supplied, so these reproductions do not identify every possible reason
for rejection.

## Opening Scan

Opening Scan failed while Koin constructed `ScanViewModel` and
`MlKitOcrProcessor`. Retracing the release stack identified a
`NullPointerException` in `TextRecognition.getClient()`.

R8's `usage.txt` listed the removed public no-argument constructors of
`CommonComponentRegistrar`, `VisionCommonRegistrar`, and `TextRegistrar`.
ML Kit discovers these classes through merged-manifest metadata and Firebase
component discovery constructs them reflectively. The transitive keep rule
retained the classes but did not preserve their constructors in this build.

The app now explicitly keeps those ML Kit registrar constructors. Shrinking,
optimization, and obfuscation remain enabled.

## Opening Follow-ups after choosing Later today

The same reminder appeared in both Due Today and Upcoming. Both sections
used its ID as a lazy-list key, producing `IllegalArgumentException: Key ...
was already used`.

Both sections now use one next-day boundary: incomplete reminders before
tomorrow's local midnight are due, and those at or after it are upcoming.
Completed reminders remain separate. Home uses the same boundary convention.
Regression tests cover later today, the final millisecond of today,
tomorrow's midnight, overdue reminders, and disjoint rendered keys.

## Validation of 1.1.3 (version code 5)

- All six JVM tests passed; the overlap regression tests failed before the fix.
- Release lint completed with zero errors and 15 warnings.
- Signed release APK and AAB built successfully; AAB signature verification passed.
- The release DEX check passed for all three registrar constructors.
- On the clean Android 16 emulator, camera capture reached OCR review;
  gallery OCR correctly extracted the sample card's name, title, company,
  email, phone, website, and address. Saving and relaunching preserved contacts.
- The previously crashing later-today reminder opened once in Follow-ups and
  moved to Completed when marked done. Camera permission denial showed the
  fallback UI. No crashes appeared in the crash buffer during these checks.

The Play-delivered split APKs and other device/Android versions still need
validation through internal testing and the pre-launch report.

## Before uploading

Run from the project root:

```sh
./gradlew testDebugUnitTest lintRelease assembleRelease bundleRelease
bash scripts/check-release-ocr.sh
```

The script inspects the actual release APK's DEX, not debug classes. Set
`ANDROID_HOME` or `APKANALYZER` if the Android SDK is not at the default macOS
location. It checks that all three reflected registrar constructors survived
R8. Keep this check when changing ML Kit, AGP, or ProGuard configuration.

Install the signed release APK on a test device and check:

1. Fresh launch and onboarding.
2. Scan with camera permission allowed and denied.
3. Capture or import an image, review OCR, and save a contact.
4. Save a reminder for later today, open Follow-ups, and mark it complete.
5. Relaunch and verify that saved contacts remain available.

Upload `app/build/outputs/bundle/release/app-release.aab`. Version 1.1.3 uses
version code 5; increase it if Play Console already contains code 5 or higher.
Retain `app/build/outputs/mapping/release/mapping.txt` with that exact bundle
for retracing production crashes. Do not publish the signing keystore.

Use Play's internal testing and pre-launch report to validate the uploaded
bundle before submitting it for production review. If another crash appears,
use that report's complete stack trace and device details to investigate it.
