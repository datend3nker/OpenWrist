# Development setup

How to get a machine ready to build OpenWrist.

## Tools

- JDK 17 or newer to start Gradle. Gradle runs its daemon on JDK 21 and
  downloads it if it is missing (`gradle/gradle-daemon-jvm.properties`).
  Not newer, because detekt 1.23 fails on JDK 25.
- Android Studio (current stable), with the Android SDK and a Wear OS
  emulator image
- `adb` for installing builds on a real watch

Gradle has to find the Android SDK. Android Studio writes its path to
`local.properties` when it opens the project. On the command line, set
`ANDROID_HOME` (for example `export ANDROID_HOME=~/Android/Sdk`) or create
`local.properties` with `sdk.dir=/path/to/sdk`. The file is not committed.

## Wear OS devices

Install and update behavior can differ between the emulator and real watches
and between Wear OS versions. Two Galaxy watches are checked below; for work
on installation, test on a real watch.

The first start downloads the whole f-droid.org index (about 63 MB). On the
`WearOS-GMS` emulator image (API 37.1, x86_64) download and import took about
two minutes (2026-10-14). Later refreshes only download changes.

On a Galaxy Watch 7 (SM-L310, Wear OS 6, API 36) with a release build, the
first download and import took about 70 seconds over Wi-Fi, using up to two
CPU cores and up to 145 MB memory (RSS). Afterwards the app used no CPU while
idle. Installing Immich Wear took 2 seconds from tapping "Install" to the
system confirmation and 2 seconds after confirming (2026-11-07). The watch
was charging, so battery use was not measured.

On a Galaxy Watch 8 (SM-L330, Android 17, API 37, One UI 9), on the charger
over Wi-Fi, with release builds (2026-12-13):

- The first download and import took 59 to 71 seconds in four runs, with up
  to 79 to 88 MB memory (PSS; 159 to 170 MB RSS). The database then holds
  175 MB. A debug build took about 4.5 minutes for the same import.
- The watch counts as a device with little memory (`ro.config.low_ram`), so
  Room leaves write-ahead logging off unless the app switches it on (see
  [architecture.md](architecture.md)). With it, a repository's preview
  loaded during the import came after 6 to 10 seconds; without it, after 25
  to 34 seconds, once the import had finished. The import took as long
  either way.
- "Allow installing apps" opens the watch's own setting (Samsung's settings
  app handles the intent), and switching it on there works without ADB.
- Installing OpenWatch's watch app from a repository and updating it from
  0.8.0 to 0.8.1 worked, both with the system confirmation. Updating
  GlucoWatch from build 21 to 22, an app OpenWrist had installed, took about
  8 seconds and needed no confirmation.

On the same emulator, installing Catima's watch build (versionCode 201) and
updating from build 200 to 201 worked, including the system confirmation
(2026-10-14). The "Install unknown apps" setting exists there and can be
switched on from OpenWrist. On watches without it:

```sh
adb shell appops set io.github.datend3nker.openwrist REQUEST_INSTALL_PACKAGES allow
```

## Testing a local repository

Try a public repository first. On Android 17 or newer, only loading a local
address should ask for Nearby devices. Deny access, check that the address
is still editable, then retry and allow access. The preview should show the
repository name and fingerprint. On older versions there is no prompt.

Use HTTPS when possible. For an HTTP-only test server, Android also needs
a cleartext exception for that specific host. For a local debug build, set
`android:networkSecurityConfig="@xml/test_network"` on the application
in `app/src/debug/AndroidManifest.xml` and create
`app/src/debug/res/xml/test_network.xml` with the following content.
Replace the example address with the test server's IP. Keep both files
local and use the repository URL with its trusted fingerprint.

```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">192.168.1.10</domain>
    </domain-config>
</network-security-config>
```

## Everyday commands

```sh
./gradlew build                # build everything
./gradlew ktlintCheck detekt   # lint
./gradlew test                 # unit tests
```

Run them before every commit, see [CONTRIBUTING.md](../CONTRIBUTING.md).
CI runs the same checks on every pull request
(`.github/workflows/ci.yml`).
`./gradlew ktlintFormat` fixes most formatting problems on its own. Lint
settings live in `.editorconfig` (ktlint) and `config/detekt/detekt.yml`
(only the differences from the detekt defaults).

## Release builds

`./gradlew assembleRelease` builds an unsigned release APK. To sign it, set
these environment variables first:

| Variable | Content |
|---|---|
| `OPENWRIST_KEYSTORE` | Path to the keystore file |
| `OPENWRIST_KEYSTORE_PASSWORD` | Password of the keystore |
| `OPENWRIST_KEY_ALIAS` | Alias of the key in the keystore |
| `OPENWRIST_KEY_PASSWORD` | Password of the key |

Keep the variables of each key in an env file outside the repository, or
copy [`signing.env.example`](../signing.env.example) to `signing-app.env`
(app signing key, for APKs) or `signing-upload.env` (Google Play upload key, see
[ADR 0007](decisions/0007-signing-key-and-stores.md)). Gradle does not read
these files, load them into the shell first:

```sh
set -a; source signing-app.env; set +a
./gradlew assembleRelease
```

Keystores (`*.jks`, `*.keystore`) and these env files are ignored by Git. Keep the key and its
passwords outside the repository and back them up: Android installs updates
only if they are signed with the same key as the installed version.

A keystore can be created with `keytool` from the JDK:

```sh
keytool -genkeypair -keystore openwrist-release.jks -alias openwrist \
  -keyalg RSA -keysize 4096 -validity 10000
```

`apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`
(from the Android SDK build tools) shows which key signed the APK.

The release build leaves out the dependency metadata block that the Android
Gradle plugin adds for Google Play. It is encrypted with a Google key, and
F-Droid compatible repositories reject APKs that contain it.

## Store metadata

Title, descriptions, icon and screenshots for F-Droid compatible
repositories live in `fastlane/metadata/android/<locale>/`, the layout that
f-droid.org and IzzyOnDroid read. English (`en-US`) and German (`de-DE`)
exist; images are shared from `en-US`.

- `short_description.txt` must stay below 80 characters.
- `images/icon.png` is a 512 × 512 rendering of the launcher icon
  (`app/src/main/res/drawable/ic_launcher_foreground.xml` on a round
  background). Render it again when the icon changes.
- `branding/Icon.svg` is the editable source of the icon (Inkscape, layers
  "Icon" and "Hintergrund (nur Vorschau)"). The launcher uses the vector
  drawables in `app/src/main/res/drawable/`, which must be updated by hand
  when the SVG changes. `branding/png/` holds renderings at 48, 96, 192 and
  512 px: `icon-release-*` (blue `#1976D2`) and `icon-debug-*` (orange
  `#F57C00`, debug builds). Render with
  `rsvg-convert -w 192 -h 192 -o icon-release-192.png branding/Icon.svg`;
  for debug, first replace `#1976d2` with `#f57c00` in a copy of the SVG.
  No raster mipmaps are needed: `minSdk` is 30, adaptive icons only. The
  same drawables draw the logo on the start screen (`AppListScreen`), and
  the README shows `icon-release-192.png`.
- `images/featureGraphic.png` (1024 × 500) is rendered from
  `branding/featureGraphic.svg` (text in Noto Sans) with
  `rsvg-convert -w 1024 -h 500`.
- The screenshots are taken on the Wear OS emulator with
  `adb exec-out screencap -p > 1.png`. They are in `phoneScreenshots`
  because that is the folder phone clients show. Assumption: whether the
  repositories would also show a `wearScreenshots` folder was not checked.
  The current ten show the release look (blue). They were taken from a
  release build signed with the debug key, because a debug build is orange.
  `branding/screenshots/` keeps a copy of the same images in the order of
  `phoneScreenshots`. The app icon of Immich Wear did not load in them.
- `changelogs/<versionCode>.txt` holds the release notes of one version,
  at most 500 bytes. Add one file per locale for every release, named after
  the `versionCode` in `app/build.gradle.kts`.

## Testing the daily update check

WorkManager does not start a periodic job before its time, also not with
`adb shell cmd jobscheduler run`. To test `UpdateCheckWorker`, enqueue it
once in a local build, for example in `UpdateCheckWorker.schedule()`:

```kotlin
WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<UpdateCheckWorker>().build())
```

Install an older version of a watch app first (on the emulator, Catima
1.0.0 from f-droid.org) so there is an update to report. Do not commit the
change.

## Testing repository links

A repository link can be sent to the emulator or a watch over ADB. It opens
the screen that adds the repository, with the address filled in:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "'fdroidrepos://apt.izzysoft.de/fdroid/repo?fingerprint=3BF0D6ABFEAE2F401707B6D966BE743BF0EEE49C2561B9BA39073711F628937A'"
```

Text typed with `adb shell input text` does not reach text fields through
the Wear OS keyboard, so this is also the easiest way to test adding a
repository.
