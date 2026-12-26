# Tap Counter (Android)

Black, full-screen tap counter inspired by the supplied screenshot. The number is white and centered. Tapping the app's content increments the number; there is no reset control. The counter is stored in Cloud Firestore under the signed-in Google user's UID, so it can be restored after reinstalling on another device when the same Google account is used.

## Firebase setup required before building

1. Create a Firebase project at https://console.firebase.google.com/.
2. Add an Android app with package name `com.example.tapcounter`.
3. Download `google-services.json` and put it in `app/google-services.json` for local builds.
4. In Firebase Authentication, enable the Google provider.
5. Create a Cloud Firestore database.
6. Publish the rules from `firestore.rules`.
7. In Firebase project settings, add your SHA-1 and SHA-256 signing certificate fingerprints for the build you use. For GitHub Actions debug builds, obtain the debug keystore fingerprint or build locally once and run `./gradlew signingReport` (or `gradle signingReport`).
8. For GitHub Actions: in repository Settings → Secrets and variables → Actions, add a repository secret named `GOOGLE_SERVICES_JSON` containing the full contents of `google-services.json`.
9. Push this project to a GitHub repository. The workflow builds on push to `main`, or manually from Actions → Build Android APK. Download the APK from the workflow run's Artifacts section.

## Notes

- The tap target is the app's entire black content area, not Android system navigation/status bars or other apps.
- The counter stops at 1,000,000,000,000 (one trillion).
- A cloud save requires internet. If offline, the app shows an error and does not silently advance the visible saved count.
- The counter has no reset/delete feature in the app. Firebase project owners can still manage backend data, so keep the project account secure.
