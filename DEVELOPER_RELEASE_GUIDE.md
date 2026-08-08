# AI FitTrack — Developer Release Guide & Update Workflow

This guide details the step-by-step workflow for maintaining and releasing new versions of **AI FitTrack** via GitHub Releases so that installed Android apps can automatically detect and install in-app updates while preserving user data.

---

## 🛠️ Step-by-Step Production Release Workflow

```
Developer Code Update ➔ Bump versionCode/versionName ➔ Push Git Tag (v1.1.0) ➔ Build Signed APK ➔ Create GitHub Release ➔ In-App Auto Detects Update ➔ User Confirms Install
```

### 1. Update Version Numbers (`app/build.gradle`)
Open `app/build.gradle` and increment `versionCode` and `versionName`:
```groovy
defaultConfig {
    applicationId "com.fittrack.ai"
    minSdkVersion 26
    targetSdkVersion 34
    versionCode 2          // Increment integer by +1
    versionName "1.1.0"    // Semantic version string (e.g. 1.1.0)
}
```

### 2. Build the Production Signed APK
Run Gradle to assemble the APK:
```bash
./gradlew.bat assembleDebug
```
The versioned APK will be generated at:
`app/build/outputs/apk/debug/AI_FitTrack_v1.1.0.apk`

### 3. Create a Version Tag & Push to GitHub
```bash
git add .
git commit -m "Release v1.1.0 - Improved AI Coach and Scanner"
git tag -a v1.1.0 -m "Release v1.1.0"
git push origin main --tags
```

### 4. Publish GitHub Release on GitHub.com
1. Go to your repository: `https://github.com/dinesh/AiFittrack`
2. Click **Releases** ➔ **Draft a new release**.
3. Select Tag: `v1.1.0`.
4. Release Title: `v1.1.0 — Improved AI Coach & Performance Fixes`.
5. Release Description (Release Notes):
   ```markdown
   - Improved AI Coach response formatting
   - Faster food photo vision scanning
   - Enhanced UI performance and dark mode contrast
   - Bug fixes
   ```
6. **Attach Binaries**: Drag and drop `AI_FitTrack_v1.1.0.apk` into the release binaries section.
7. Click **Publish Release**.

---

## 📲 How Installed Apps Receive the Update

1. Installed apps automatically check `https://api.github.com/repos/dinesh/AiFittrack/releases/latest`.
2. The app compares `v1.1.0` with `BuildConfig.VERSION_NAME` (`1.0.0`).
3. App presents the **New Update Available 🚀** bottom sheet dialog displaying release notes.
4. Tapping `[ Update Now ]` downloads `AI_FitTrack_v1.1.0.apk` with live progress (0% ➔ 100%).
5. The native Android Package Installer launches so the user can confirm installation without losing any Room database records or settings.

---

## 🔐 Keystore Signing Consistency

> [!IMPORTANT]
> Android requires all future production APK updates to be signed using the **SAME signing key certificate**. Never switch signing keys across releases, or Android will reject the update.
