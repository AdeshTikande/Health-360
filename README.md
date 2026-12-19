

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/28939473-1392-4800-97a4-ba02e89caaa5

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` from `.env.example` if you need to configure payment integrations.
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device

## Firebase and AI setup

Phone verification and AI diet plans use Firebase. Add an Android app to the Firebase project with package name
`com.aistudio.health360.qyzdkt`, enable **Authentication > Sign-in method >
Phone**, and download its `google-services.json` into `app/google-services.json`.
The Google Services Gradle plugin is applied when this file is present. For
GitHub Actions APK builds, add the file contents as the repository Actions
secret `GOOGLE_SERVICES_JSON`; builds stop instead of publishing an APK without
Firebase configuration. Add the SHA-1 and SHA-256 fingerprints of the signing
certificate used for the APK to the Firebase Android app settings. Enable
**Firebase AI Logic** and the Gemini Developer API in the same project for diet
plan generation. The current phone input is India-only and automatically sends
to the `+91` country code.

AI chat uses the xAI Grok API through a Firebase callable function so the xAI
API key is not included in the Android app. From the repository root, select the
Firebase project and configure and deploy the function:

```sh
firebase use <firebase-project-id>
firebase functions:secrets:set XAI_API_KEY
firebase deploy --only functions:chatWithGrok
```

Paste the xAI API key only into the Firebase CLI prompt. Do not put it in `.env`,
`google-services.json`, or app source code. Chat sends the current message and
up to 10 previous chat messages to xAI; the locally stored user profile is not
sent. The function requires a signed-in Firebase user and has a three-instance
cap. Review xAI's data handling and configure billing limits in the xAI and
Google Cloud consoles before production use.

For the debug APK release workflow, add these repository Actions secrets:
`GOOGLE_SERVICES_JSON` (the complete Firebase Android config),
`DEBUG_KEYSTORE_BASE64` (a base64-encoded keystore), `DEBUG_KEYSTORE_PASSWORD`,
`DEBUG_KEY_ALIAS`, and `DEBUG_KEY_PASSWORD`. Use the same keystore for every
release build and register its SHA-1 and SHA-256 certificate fingerprints in
Firebase; replacing it invalidates Firebase app verification for installed APKs.
Create the keystore once with `keytool`, encode it with
`base64 -w 0 health360-debug.keystore`, then add the values under the repository's
**Settings > Secrets and variables > Actions**. Never commit the keystore or its
passwords.

Without Firebase configuration and the corresponding services enabled, phone
verification displays a configuration error and onboarding cannot continue.
Chat also requires the deployed `chatWithGrok` function and its `XAI_API_KEY`
secret. Only a code sent for the entered number and accepted by Firebase can
verify the phone.
