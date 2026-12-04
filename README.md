# ScanToCanvas

Android app that scans paper pages with the phone camera, builds one PDF, and submits that PDF to an Instructure Canvas assignment.

This project is not affiliated with Instructure. It does not need a Play Store listing. Install the APK directly.

## Install the APK on your phone

This PC does not have the Android SDK, so the APK has to be built once in Android Studio. Studio downloads the SDK and signs the APK for you.

1. Install [Android Studio](https://developer.android.com/studio). Use the JDK that comes with it (JDK 17 or newer). The Java 8 install on this PC is not enough.
2. Open the folder `C:\Users\medha\ScanToCanvas` and let Gradle sync finish. If it asks to download Android SDK 37, accept.
3. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. When the build finishes, use **locate** in the notification. The file is:

   `app/build/outputs/apk/debug/app-debug.apk`

5. Copy that file to the phone (USB, Drive, or email to yourself).
6. On the phone, open the APK. If Android blocks it, allow installs for the app you used to open the file (Files, Chrome, or Drive): **Settings > Apps > Special app access > Install unknown apps**.
7. Install, then open ScanToCanvas.

A USB install from the computer also works, after you enable Developer options and USB debugging:

```bat
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

`assembleDebug` signs the APK with the debug keystore on this computer (`%USERPROFILE%\.android\debug.keystore`). You can install that APK on your phone. If you later build the same app on another computer, Android will refuse the update until you uninstall the old copy, because the signing key changed.

To keep one key for every future update, create a keystore once and point Gradle at it:

```bat
keytool -genkeypair -v -keystore keystore\scan-to-canvas.jks -alias scantocanvas -keyalg RSA -keysize 2048 -validity 10000
```

Copy `keystore.properties.example` to `keystore.properties`, set the passwords, then build **Generate Signed App Bundle or APK** or `gradlew assembleRelease`. Without that file, the release APK is still installable because it falls back to the debug key.

## What the phone needs

- Android 8.0 or newer (API 26).
- A camera.
- Google Play services. The scanner UI, edge detection, crop, and enhancement come from Play services, not from a Play Store listing of this app. The first scan can take a moment while that scanner module downloads. Phones without Play services cannot scan.

The app asks for the camera and for internet. It does not request storage permission. A saved copy goes to Downloads on Android 10 and newer, or to the app's private Documents folder on older versions. Share is always available after the PDF is created.

## First launch

1. In a browser, open your Canvas site and sign in.
2. Go to **Account > Settings**.
3. Under **Approved Integrations**, choose **New Access Token**.
4. Purpose: `ScanToCanvas`. Copy the token. Canvas shows it only once.
5. In the app, enter the site address, such as `https://yourschool.instructure.com`, and the token.
6. The app calls `GET /api/v1/users/self`. If Canvas accepts the token, the URL and token are stored with EncryptedSharedPreferences (Android Keystore). You are not asked again unless you change or remove them in Settings.

If **New Access Token** is missing, the school has disabled personal access tokens.

The token is sent only to that Canvas host, as `Authorization: Bearer …`. It is not written into the PDF and backup of the encrypted preferences file is excluded.

## Using the app

1. **Scan document.** ML Kit's full scanner finds the page, lets you fix the crop, and can enhance the image. You can add more pages, including a photo from the gallery, up to 25 pages.
2. Review, reorder, or delete pages, name the PDF, and optionally save a local copy.
3. **Submit to Canvas.** Pick an active course, then an assignment that allows file uploads. Locked assignments are shown but cannot be selected.
4. The app uploads the PDF with Canvas's three-step file upload, then creates an `online_upload` submission.
5. Settings can switch light, dark, or system theme, replace the URL or token, or delete the saved account.

## Project layout

Kotlin, Jetpack Compose, Material 3, min SDK 26, target SDK 36, compile SDK 37.

```
app/src/main/java/com/scantocanvas/app/
  domain/            models, URL and token checks, repository interfaces
  data/local/        encrypted Canvas credentials, theme preference
  data/remote/       Retrofit Canvas API and the multipart upload
  data/repository/   repository implementations
  ui/                Compose screens and ViewModels
```

ViewModels talk to repositories. `AppContainer` in `ScanToCanvasApp` constructs them. There is no hardcoded token or URL.

Canvas calls:

- `GET /api/v1/users/self`
- `GET /api/v1/courses?enrollment_state=active`
- `GET /api/v1/courses/:id/assignments`
- `POST /api/v1/courses/:course/assignments/:assignment/submissions/self/files`
- `POST` the file to the returned `upload_url` with every `upload_params` field unchanged and the file part last. That request does not send the Canvas token.
- `POST /api/v1/courses/:course/assignments/:assignment/submissions` with `submission[submission_type]=online_upload` and `submission[file_ids][]`

Unit tests for the URL, token, file name, assignment filter, and error parser live in `app/src/test`.

## If Gradle sync fails

- Use Android Studio's JDK, not the system Java 8.
- This project uses Android Gradle Plugin 9.5.0, Gradle 9.6.0, and Kotlin 2.4.20. Built-in Kotlin is on, so the Kotlin Android plugin is not applied. The Compose compiler plugin is applied and must stay on the same Kotlin version.
- `compileSdk` is set as `compileSdk { version = release(37) }`. If a sync error says `release` is unresolved, change that block in `app/build.gradle.kts` to `compileSdk = 37`.
