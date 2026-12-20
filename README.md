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
  <strong>App Version:</strong> <code>1.6.3</code> (versionCode <code>26</code>) &nbsp;•&nbsp;
  <strong>Android:</strong> 8.0+ (API 26) to Android 16+ &nbsp;•&nbsp;
  <strong>Package:</strong> <code>com.aistudio.ioskeyboard.qxmcu</code>
</p>

---

## Downloads

| Link | URL |
| :--- | :--- |
| **Version1.0 Release Page** | https://github.com/Elkims999/Khankeys/releases/tag/Version1.0 |
| **All Published Releases** | https://github.com/Elkims999/Khankeys/releases |
| **Direct APK Asset (once workflow publishes)** | `https://github.com/Elkims999/Khankeys/releases/download/Version1.0/Khankeys-Version1.0.apk` |

*(The direct APK download URL becomes active immediately after the **Android Release Build** GitHub Actions workflow finishes uploading `Khankeys-Version1.0.apk` to the existing `Version1.0` release. GitHub's built-in `Source code (zip)` and `Source code (tar.gz)` assets remain untouched.)*

---

## Features

- **Liquid Glass UI & Live Blur** — Floating pill navigation dock with real-time scroll-under blur on Android 12+ (smooth frosted fallback on Android 8–11) and an animated Light/Dark Sun ↔ Crescent Moon toggle.
- **28 Free Custom Themes** — Sculpted 3D, dark, minimal, playful, and classic themes with per-key customization, wallpaper support, liquid intensity/blur sliders, a Reset button, and a **Liquid Glass Keys** OFF toggle.
- **Smooth Typing Engine** — Fast touch handling, glide/gesture typing, offline autocorrect & predictions, spacebar cursor trackpad, swipe-to-undo/redo, and swipe-to-delete words.
- **iOS-Style Sound & Haptics** — *iOS*, *iOS Classic (Tock)*, *iOS 17–18 (Crisp)*, and *iOS 26 (Liquid)* sound packs plus customizable Taptic-style vibration patterns.
- **Clipboard Manager with Images** — Paste text, screenshots, and copied images directly from the keyboard drawer.
- **Emoji Support** — Automatic blank-box (`□`) glyph filtering plus support for importing a local color emoji `.ttf` font file in **Tools**.
- **Offline Voice Dictation & Translation** — Vosk offline speech recognition and Google ML Kit on-device translation.
- **Global Search** — Instant fuzzy search across all KhanKeys settings.
- **Privacy First** — No keystroke logging, no analytics, and no broad storage permissions required.

---

## Installation Instructions

1. Download **`Khankeys-Version1.0.apk`** from the [Version1.0 Release](https://github.com/Elkims999/Khankeys/releases/tag/Version1.0).
2. Open the downloaded `.apk` file on your Android phone (**Android 8.0 Oreo or newer**).
3. If prompted, allow your browser or file manager to **Install unknown apps**.
4. Tap **Install**, then open **KhanKeys**.
5. Complete the 2-step setup card on the Home screen:
   - Tap **Turn on KhanKeys** in Android Input Method settings.
   - Tap **Choose** and select **KhanKeys** as your active keyboard.

---

## Automated APK Build & Upload to `Version1.0`

`.github/workflows/android-release.yml` builds the signed release APK from `app/build.gradle.kts`, verifies metadata and V2/V3 signing with `aapt2` and `apksigner`, and attaches **`Khankeys-<tag>.apk`** directly to the existing release (preserving `Source code (zip)` and `Source code (tar.gz)`).

### 1. Create a Private Release Keystore (one time, on your computer)

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Back up `my-upload-key.jks` safely — **never commit it to GitHub**.

Encode it to base64:

```bash
# Linux / macOS
base64 -w 0 my-upload-key.jks

# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))
```

### 2. Add GitHub Actions Secrets

Open **https://github.com/Elkims999/Khankeys/settings/secrets/actions** and add:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64 output of `my-upload-key.jks` |
| `STORE_PASSWORD` | Your keystore password |
| `KEY_PASSWORD` | Your key password |

### 3. Build & Upload `Khankeys-Version1.0.apk`

1. Open **https://github.com/Elkims999/Khankeys/actions/workflows/android-release.yml**
2. Click **Run workflow**.
3. Leave `release_tag` set to **`Version1.0`** and click **Run workflow**.

When the run finishes, `Khankeys-Version1.0.apk` will appear automatically on the existing **Version1.0** release right next to `Source code (zip)` and `Source code (tar.gz)`.

### 4. Future Releases

For future versions, update `versionCode` and `versionName` in `app/build.gradle.kts`, commit and push, then push a tag matching `v*` or `Version*`:

```bash
git tag Version1.1
git push origin Version1.1
```

GitHub Actions will automatically build, verify, and attach `Khankeys-Version1.1.apk` to the matching release.

---

## Project Metadata

- **App Name:** KhanKeys
- **Namespace:** `org.iosclone.keyboard`
- **Application ID:** `com.aistudio.ioskeyboard.qxmcu`
- **Version:** `1.6.3` (`versionCode = 26`)
- **Min / Target / Compile SDK:** `26` / `37` / `37`
- **Signing Alias:** `upload` (configured via `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`)
- **Creator:** Elkims wrld999
