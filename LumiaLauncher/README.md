# LumiaLauncher

Android launcher with Windows Phone 7-style tiles, app list, pinned apps, dialer shortcut, accent colors and light/dark theme.

## Build
Run from this directory:
`gradle assembleDebug`

The lock-screen activity is a visual overlay/demo only. It is not Android's secure lock screen and must not be used as device security. Android system lock remains authoritative.

APK is published as a GitHub Actions artifact after a successful workflow run.
