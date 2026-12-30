# Keepsake

A vintage camera app for Android, built entirely inside a rootless Podman container. No JDK, Android SDK, or Gradle needs to be installed on the host.

- Fully on-device: no accounts, no ads, no analytics. Network is only used when checking for app updates.
- Saves photos to `Pictures/Keepsake` via MediaStore.
- 8 original vintage cameras on a wooden shelf (`Golden Summer`, `Portrait 70`, `Chrome Slide`, `Instant`, `Disposable`, `Silver 1920`, `Noir`, `Tape 88`) plus custom presets on a **My cameras** shelf.
- Unified GLSL ES 2.0 shader pipeline drives live preview (`Media3Effect`), captured photos (offscreen EGL), and non-destructive photo import editing.

## One-time setup

Install Podman on Fedora (WSL2):

```bash
sudo dnf install -y podman
```

Keep the repository in the WSL filesystem (for example `~/projects/keepsake`), not under `/mnt/c`.

## Build

```bash
./build.sh debug     # APK in dist/keepsake-debug.apk
./build.sh release   # APK in dist/keepsake-release.apk (+ dist/keepsake.apk and .sha256)
./build.sh test      # unit tests
./build.sh lint      # Android lint
```

The first run builds the container image and downloads Gradle dependencies into the named `keepsake-gradle-cache` volume. Subsequent builds reuse both.

Install a debug APK on a connected phone (no emulator):

```bash
adb install -r dist/keepsake-debug.apk
```

or copy `dist/keepsake-debug.apk` to the phone and install it.

## Signed release build

Store your release keystore **outside the repository** and pass it into the container read-only using environment variables. Never commit the keystore or passwords.

```bash
export KEEPSAKE_KEYSTORE_PATH="$HOME/.keys/keepsake-release.jks"
export KEEPSAKE_KEYSTORE_PASSWORD="your-store-password"
export KEEPSAKE_KEY_ALIAS="keepsake"
export KEEPSAKE_KEY_PASSWORD="your-key-password"
./build.sh release
```

> **Important:** Back up your release keystore safely (e.g., encrypted offline backup / password manager). Losing it means future updates can no longer install over the existing app on the phone.

Android developer verification is rolling out globally in 2027. Register the app with a free limited distribution account:
https://developer.android.com/developer-verification/guides

## Releases & in-app updater

1. Set your public GitHub repo slug in `app/src/main/java/app/keepsake/camera/AppConfig.kt` (`GITHUB_REPO`).
2. Increment `versionCode` and `versionName` in both `app/build.gradle.kts` and `AppConfig.kt`.
3. Build a signed release (`./build.sh release`), which writes `dist/keepsake.apk` and `dist/keepsake.apk.sha256`.
4. Publish a GitHub release tagged `vX.Y.Z` with short notes and attach `keepsake.apk` and `keepsake.apk.sha256`.

The app checks once per day on launch (silently failing when offline) and on demand from **Settings -> Check for updates**.

## Customizing the gift

- **Welcome note:** edit `app/src/main/res/values/strings.xml` (`welcome_title`, `welcome_subtitle`, `welcome_body`, `welcome_signature`, `welcome_button`).
- **Camera illustrations:** replace any `draw*` function in `app/src/main/java/app/keepsake/camera/ui/CameraArt.kt`.

## Remove container image and caches

```bash
podman image rm localhost/keepsake-builder:latest
podman volume rm keepsake-gradle-cache
```
