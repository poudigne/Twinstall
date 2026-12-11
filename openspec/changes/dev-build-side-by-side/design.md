## Decisions

- **`applicationIdSuffix = ".dev"`** on the debug build type. The Kotlin package (`io.github.poudigne.twinstall`) stays, so component names become `io.github.poudigne.twinstall.dev/io.github.poudigne.twinstall.MainActivity`.
- **Label via the debug manifest** (`tools:replace="android:label"`) rather than overriding `app_name`, so in-app text (the header "Twinstall") and the tests that read it are unchanged.
- **Icon:** `src/debug/res/drawable/ic_launcher_foreground.xml` redraws the two screens and writes "DEV" in dark paths on the lower screen; `src/debug/res/values/colors.xml` turns the background amber (`#FF5A3A0A`). The monochrome layer reuses the foreground, so themed icons show "DEV" too.
- **Self-update:** `SelfUpdate.RELEASE_PACKAGE` is the release ID, used as `SelfUpdate.app.packageName` (the downloaded APK's expected package). `isSelf` matches both IDs, so neither build shows a Twinstall card. Version comparison still uses the running build's `VERSION_NAME`.
- **No `versionNameSuffix`:** `VersionTest` and the lenient comparison expect `X.Y.Z`; the icon and label are enough to tell the builds apart.
