# Keepsake

A vintage camera app for Android, built entirely inside a rootless Podman container. No JDK, Android SDK, or Gradle needs to be installed on the host.

## One-time setup

Install Podman on Fedora (WSL2):

```bash
sudo dnf install -y podman
```

Keep the repository in the WSL filesystem (for example `~/projects/keepsake`), not under `/mnt/c`.

## Build

```bash
./build.sh debug     # APK in dist/keepsake-debug.apk
./build.sh release   # APK in dist/keepsake-release.apk
./build.sh test      # unit tests
./build.sh lint      # Android lint
```

The first run builds the container image and downloads Gradle dependencies into the named `keepsake-gradle-cache` volume. Subsequent builds reuse both.

Install a debug APK on a connected phone (no emulator):

```bash
adb install -r dist/keepsake-debug.apk
```

or copy the APK to the phone and open it.

## Remove container image and caches

```bash
podman image rm localhost/keepsake-builder:latest
podman volume rm keepsake-gradle-cache
```
