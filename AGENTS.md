## 0. Agent rules
- Read this whole file first. Copy sections 0, 3 and 9 into `AGENTS.md`.
- Build one milestone at a time (section 10). Each must compile and pass tests before the next. Commit after each.
- Never install JDK, Android SDK or Gradle on the host. All builds run in the container.
- Use the latest stable library versions. Check official docs, then pin them in `gradle/libs.versions.toml`.
- Ask the owner before: changing the stack, adding a paid or network service, or touching the signing key.

## 3. Container setup
- Host: Windows 11 + Fedora on WSL2. Rootless Podman (`sudo dnf install -y podman`). No Docker.
- Keep the repo in the WSL filesystem (`~/projects/keepsake`), not `/mnt/c`.
- `Containerfile`: the JDK version required by the current Android Gradle Plugin, Android command line tools, platform, build tools.
- `build.sh` wraps `podman run` (use `--userns=keep-id` so output files belong to the host user): `./build.sh debug | release | test | lint`
- Gradle cache in a named volume. APKs output to `./dist/`.
- No emulator. Testing is on a real phone: copy the APK over and install.
- README must list the one-time Podman install command and how to remove image and volumes.

## 9. Signing and distribution
- One release keystore, stored outside the repo, passed into the container read-only. Passwords via environment variables. Never commit either.
- Tell the owner to back up the keystore. Losing it means updates can no longer install over the app.
- Android developer verification is rolling out (global in 2027). The owner should register the app with a free limited distribution account: https://developer.android.com/developer-verification/guides
- Always include a clear, bulleted changelog in every GitHub release description, do not use markdown formatting only use numbered or bulleted points as we don't have markdown renderer in changelog pop-up and we don't plan to add one anytime sooner.
