## Decisions

- **`applicationIdSuffix = ".dev"`** on the debug build type. The Kotlin package (`io.github.poudigne.twinstall`) stays, so component names become `io.github.poudigne.twinstall.dev/io.github.poudigne.twinstall.MainActivity`.
- **Launcher label via the debug manifest** (`tools:replace="android:label"`).
- **In-app title:** a new `app_title` string ("Twinstall"; "Twinstall (dev)" in `src/debug/res/values/strings.xml`) used by the header, the Start menu and About.
- **Icon:** `src/debug/res/drawable/ic_launcher_foreground.xml` redraws the two screens and writes "DEV" in dark paths on the lower screen; `src/debug/res/values/colors.xml` turns the background amber (`#FF5A3A0A`). The monochrome layer reuses the foreground, so themed icons show "DEV" too.
- **Self-update:** `SelfUpdate.RELEASE_PACKAGE` is the release ID, used as `SelfUpdate.app.packageName` (the downloaded APK's expected package). `isSelf` matches both IDs, so neither build shows a Twinstall card. Version comparison still uses the running build's `VERSION_NAME`.
- **`versionNameSuffix = "-dev"`** (the header shows "Version 1.0.0-dev"). Not 0.0.0: a dev build would then always see the latest release as newer and flag a Twinstall update. The lenient comparison ignores the `-dev` suffix, so the dev build compares as its base version; `VersionTest` strips it.
