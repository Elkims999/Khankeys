<p align="center">
  <img src="app/src/main/res/drawable/khankeys_logo.png" alt="KhanKeys Logo" width="112" />
</p>

<h1 align="center">KhanKeys</h1>

<p align="center">
  Customizable Android keyboard with Liquid Glass styling, 28 free handcrafted themes, smooth typing, iOS-style sound packs, image clipboard, offline voice dictation, and on-device translation.
  <br />
  Crafted by <strong>Elkims wrld999</strong>
</p>

<p align="center">
  <strong>Latest Version:</strong> <code>v1.6.3</code> (versionCode <code>26</code>) &nbsp;•&nbsp;
  <strong>Android:</strong> 8.0+ (API 26) to Android 16+ &nbsp;•&nbsp;
  <strong>Package:</strong> <code>com.aistudio.ioskeyboard.qxmcu</code>
</p>

---

## Downloads

> **Setup Note:** After connecting and pushing this project to your GitHub repository, replace `<OWNER>/<REPO>` below with your actual GitHub username and repository name.

| Asset | Direct Link |
| :--- | :--- |
| **Latest APK Download** | `https://github.com/<OWNER>/<REPO>/releases/latest/download/KhanKeys-v1.6.3.apk` |
| **Latest Release Page** | `https://github.com/<OWNER>/<REPO>/releases/latest` |
| **All Published Releases** | `https://github.com/<OWNER>/<REPO>/releases` |
| **Source Code ZIP** | `https://github.com/<OWNER>/<REPO>/releases/latest/download/KhanKeys-v1.6.3-Source.zip` |
| **Complete Package ZIP** | `https://github.com/<OWNER>/<REPO>/releases/latest/download/KhanKeys-v1.6.3-Full-Package.zip` |
| **SHA-256 Checksums** | `https://github.com/<OWNER>/<REPO>/releases/latest/download/SHA256SUMS.txt` |

Each versioned GitHub Release keeps its own permanent assets (`KhanKeys-<tag>.apk`, `KhanKeys-<tag>-Source.zip`, `KhanKeys-<tag>-Full-Package.zip`, and `SHA256SUMS.txt`). Older releases are never deleted or overwritten.

---

## Features

- **Liquid Glass UI & Live Blur** — Floating pill navigation dock with real-time scroll-under blur on Android 12+ (smooth frosted fallback on Android 8–11) and an animated Light/Dark Sun ↔ Crescent Moon toggle.
- **28 Free Custom Themes** — Includes sculpted 3D, dark, minimal, playful, and classic themes with per-key customization, wallpaper support, liquid intensity/blur sliders, a one-tap Reset button, and a **Liquid Glass Keys** OFF toggle.
- **Smooth Typing Engine** — Fast touch handling, glide/gesture typing, offline autocorrect & predictions, spacebar cursor trackpad, swipe-to-undo/redo, and swipe-to-delete words.
- **iOS-Style Sound & Haptics** — Includes *iOS*, *iOS Classic (Tock)*, *iOS 17–18 (Crisp)*, and *iOS 26 (Liquid)* sound packs plus customizable Taptic-style vibration patterns.
- **Clipboard Manager with Images** — Paste text, screenshots, and copied images directly from the keyboard drawer.
- **Emoji Support** — Automatic blank-box (`□`) glyph filtering plus support for importing a local color emoji `.ttf` font file in **Tools**.
- **Offline Voice Dictation & Translation** — Vosk offline speech recognition and Google ML Kit on-device translation.
- **Global Search** — Instant fuzzy search across all KhanKeys settings.
- **Privacy First** — No keystroke logging, no analytics, and no broad storage permissions required.

---

## Installation Instructions

1. Download **`KhanKeys-v1.6.3.apk`** from the **Releases** page above.
2. Open the downloaded `.apk` file on your Android device (**Android 8.0 Oreo or newer**).
3. If prompted, allow your browser or file manager to **Install unknown apps**.
4. Tap **Install**, then open **KhanKeys**.
5. Follow the 2-step setup card on the Home screen:
   - Tap **Turn on KhanKeys** in Android Input Method settings.
   - Tap **Choose** and select **KhanKeys** as your active keyboard.

---

## Updating KhanKeys

1. Download the newer release APK from the **Releases** page.
2. Install it directly over your existing installation — **do not uninstall first** if you want to keep your themes, settings, learned words, and clipboard items.
3. All signed releases built with the same upload keystore preserve the app's signing identity so Android updates seamlessly.

*(Tip: Back up your dictionary and settings inside **Settings → Backup & Restore** before major upgrades.)*

---

## Troubleshooting

- **"App not installed" / signature conflict:** You may have an older debug-signed build installed alongside a release-signed build. Back up your settings, uninstall the conflicting build, then install the new release APK.
- **Keyboard does not appear after installing:** Open **Android Settings → System → Languages & input → On-screen keyboard** and make sure **KhanKeys** is toggled ON.
- **No blur under the navigation bar:** Real-time GPU blur requires **Android 12 (API 31) or higher**. Android 8–11 devices automatically use a fast translucent frosted glass style.
- **Emoji boxes (`□`):** KhanKeys automatically filters unsupported glyphs. You can also import a local color emoji `.ttf` file from **Tools**.

---

## Building from Source

### Requirements
- **JDK 17**
- **Android SDK** (`compileSdk 37`, `minSdk 26`, `targetSdk 37`)
- **Gradle 9.3.1** (included via `./gradlew`)

### Local Commands

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK (signed with local debug.keystore)
./gradlew :app:assembleDebug

# Build signed release APK (requires upload keystore environment variables)
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease

# Verify and package release distribution ZIPs
./scripts/package-release.sh v1.6.3 app/build/outputs/apk/release/app-release.apk
```

---

## Automated GitHub Releases (GitHub Actions)

This repository includes `.github/workflows/android-release.yml`. Whenever you push a new version tag (for example `v1.6.4`), GitHub Actions automatically:

1. Sets up JDK 17, Android SDK, and Gradle.
2. Runs unit tests.
3. Decodes your private upload keystore from GitHub Secrets (never committed to git).
4. Builds and verifies the signed release APK (`aapt2` metadata + `apksigner` signature check).
5. Packages `KhanKeys-<tag>.apk`, `KhanKeys-<tag>-Source.zip`, `KhanKeys-<tag>-Full-Package.zip`, and `SHA256SUMS.txt`.
6. Publishes a new, permanent versioned **GitHub Release** without altering older releases.

### Required GitHub Secrets

Open **Repository Settings → Secrets and variables → Actions** and add:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your private `.jks` upload keystore (alias `upload`) |
| `STORE_PASSWORD` | Your keystore password |
| `KEY_PASSWORD` | Your key password |

To base64-encode an existing keystore locally (never commit the output file):

```bash
base64 -w 0 my-upload-key.jks
```

### Publishing a New Version

1. Update `versionCode` and `versionName` in `app/build.gradle.kts` (and update `RELEASE_NOTES.md`).
2. Commit and push to your default branch.
3. Create and push a version tag:

```bash
git tag v1.6.4
git push origin v1.6.4
```

GitHub Actions will build, verify, package, and publish the release automatically.

---

## Project Metadata

- **App Name:** KhanKeys
- **Namespace:** `org.iosclone.keyboard`
- **Application ID:** `com.aistudio.ioskeyboard.qxmcu`
- **Version:** `1.6.3` (`versionCode = 26`)
- **Min / Target / Compile SDK:** `26` / `37` / `37`
- **Creator:** Elkims wrld999
