# Keepsake: Vintage Camera App (Agent Handover Spec)

## 0. Agent rules
- Read this whole file first. Copy sections 0, 3 and 9 into `AGENTS.md`.
- Build one milestone at a time (section 10). Each must compile and pass tests before the next. Commit after each.
- Never install JDK, Android SDK or Gradle on the host. All builds run in the container.
- Use the latest stable library versions. Check official docs, then pin them in `gradle/libs.versions.toml`.
- Ask the owner before: changing the stack, adding a paid or network service, or touching the signing key.

## 1. Product
- A gift: a retro camera app for the owner's elder sister. Android APK, sideloaded.
- Photos only (no video), from the live camera, or imported from the gallery and edited.
- Fully on device. No accounts, ads or analytics. Network is used only for updates.
- Must feel simple: open, shoot, saved.

## 2. Stack
- Kotlin, Jetpack Compose, single module, MVVM with coroutines and Flow
- CameraX (preview, photo)
- Media3 Effect with custom GLSL shaders, `androidx.camera:camera-effects`, `androidx.camera.media3:media3-effect`
- DataStore (settings, custom presets)
- minSdk 26, target latest stable SDK
- Package ID: `app.keepsake.camera`

## 3. Container setup
- Host: Windows 11 + Fedora on WSL2. Rootless Podman (`sudo dnf install -y podman`). No Docker.
- Keep the repo in the WSL filesystem (`~/projects/keepsake`), not `/mnt/c`.
- `Containerfile`: the JDK version required by the current Android Gradle Plugin, Android command line tools, platform, build tools.
- `build.sh` wraps `podman run` (use `--userns=keep-id` so output files belong to the host user): `./build.sh debug | release | test | lint`
- Gradle cache in a named volume. APKs output to `./dist/`.
- No emulator. Testing is on a real phone: copy the APK over and install.
- README must list the one-time Podman install command and how to remove image and volumes.

## 4. Image pipeline
- One effect definition (parameters + shaders) drives preview, photo and import. Output must match the preview.
- Preview: `Media3Effect` targeting `PREVIEW`.
- Photos: capture at full resolution, then run the same shaders offscreen (`Media3Effect` is not the photo path).
- Use the phone's own camera processing: keep default CameraX capture quality. Offer CameraX Extensions (HDR, Night, Auto) for photos only where the device reports support and it works alongside effects. Otherwise hide the toggle.
- Imported media: never overwrite the original.

## 5. Cameras (each look is one physical camera)
| Name | Character |
|---|---|
| Golden Summer | warm, faded blacks, soft grain |
| Portrait 70 | creamy skin tones, low contrast |
| Chrome Slide | punchy color, deep shadows |
| Instant | washed, cyan shadows, white instant frame |
| Disposable | flash look, heavy vignette, date stamp |
| Silver 1920 | sepia or black and white, scratches |
| Noir | high contrast black and white |
| Tape 88 | scanlines, chroma bleed, line jitter, camcorder timestamp |

Do not use real film or camera brand names.

## 6. Effects and editing
- Stackable layers: color grade, grain, vignette, bloom, soft blur, chromatic aberration, light leaks, dust, scratches, date stamp, frames, borders.
- Controls: preset, then intensity slider, then "Tweak" panel (per effect on/off and strength, exposure, contrast, saturation, temperature, fade).
- Date stamp: toggle, custom date, color, position.
- Save, rename and delete custom presets.
- Overlays are procedural or CC0. Record sources in `ASSETS.md`.

## 7. UI (retro camera body)
Flow: open app > shelf > pick camera > shoot > switch in place or return to shelf.

- **Shelf (home):** always the start screen. Wooden shelves holding one illustrated camera per look, with name labels. Tap: the camera lifts off and zooms into the viewfinder. Gallery and Settings are reachable from here.
- **Camera art:** original 2.5D illustrations as vector drawables or Compose Canvas, layered for depth and shadow. Each has a distinct silhouette matching its look (instant, disposable, camcorder, box camera and so on). No copies of real branded models. Each art file is swappable so the owner can replace it.
- **Camera screen:** one shared layout for all cameras. Only accent colors, name and filter change. Viewfinder window, large shutter, flash, front/back flip, timer, zoom, thumbnail of last shot.
- **Switching:** swipeable mini shelf at the bottom, plus a button that opens the full shelf. Back gesture returns to the shelf.
- **Custom presets:** appear on their own "My cameras" shelf, using a base camera's art with a user name and color.
- Editor: before/after on long press, preset strip, Tweak panel, save.
- Gallery: items made by the app, with share and delete.
- Settings: date stamp, save quality, shutter sound, version, "Check for updates".
- Leatherette and metal styling, warm palette, haptics on shutter.
- Include a short personal welcome screen with editable text in `strings.xml`.
- Save to `Pictures/Keepsake` through MediaStore.
- Ask only for the camera permission at first use. Import uses the system photo picker.

## 8. Updater
- Source: latest release from a public GitHub repo (repo name in one config constant).
- Each release: tag `vX.Y.Z`, `keepsake.apk`, `keepsake.apk.sha256`, short notes.
- Check on launch (at most once a day) and from Settings.
- Show notes, download with progress, verify SHA-256, then open the Android installer (`FileProvider`, `REQUEST_INSTALL_PACKAGES`).
- Fail silently when offline.
- `versionCode` increases every release.

## 9. Signing and distribution
- One release keystore, stored outside the repo, passed into the container read-only. Passwords via environment variables. Never commit either.
- Tell the owner to back up the keystore. Losing it means updates can no longer install over the app.
- Android developer verification is rolling out (global in 2027). The owner should register the app with a free limited distribution account: https://developer.android.com/developer-verification/guides

## 10. Milestones
1. Container, empty app, `./build.sh debug` produces an APK
2. Camera preview, photo capture, save to gallery
3. Shader pipeline, 3 presets, live preview and matching photo
4. All cameras, effects, Tweak panel, custom presets
5. Import and edit photos
6. Camera art, shelf, mini shelf, retro UI, gallery, settings, welcome screen
7. Updater, signed release, README

## 11. Done when
- Photo output matches the preview, including orientation and front camera.
- Preview stays smooth (about 30 fps) on a mid-range phone.
- Imported large photos export without crashing.
- App works in airplane mode.
- Updating from version N to N+1 keeps settings and presets.
- Unit tests cover version comparison, preset save/load and checksum verification.
