package app.keepsake.camera

/** Central release configuration constants. */
object AppConfig {
    /**
     * Public GitHub repository checked for app updates, formatted as "owner/repo".
     * Each release should use tag `vX.Y.Z` and attach `keepsake.apk` and `keepsake.apk.sha256`.
     */
    const val GITHUB_REPO = "ni3rav/keepsake"

    const val VERSION_NAME = "0.3.2"
    const val VERSION_CODE = 7
    const val UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
}
