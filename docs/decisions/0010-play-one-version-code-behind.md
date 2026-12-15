# 0010: Google Play builds are one versionCode behind F-Droid

- **Status:** proposed
- **Date:** 2026-12-15

## Context

On a watch, installing an app without a store needs adb, which most users do
not have set up. Google Play is the easy way to install OpenWrist the first
time. After that, OpenWrist should update itself like any other app from an
F-Droid repository (IzzyOnDroid, f-droid.org).

Android installs an update only if it has the same signing key and a higher
`versionCode`. The signing key is already the same in every store
([ADR 0007](0007-signing-key-and-stores.md)). If Play and F-Droid shipped
the same `versionCode`, OpenWrist would never see the F-Droid build as an
update to a Play install.

## Decision

Both stores ship the same code and features, but Google Play gets a
`versionCode` one lower than F-Droid:

- `versionCode` in `app/build.gradle.kts` is the F-Droid number. It is odd
  and goes up by 2 per release (0.1.1: 3, next release: 5).
- The release workflow builds with `-Popenwrist.googlePlay`, which lowers
  the `versionCode` by one (0.1.1: 2).
- One changelog per release, named after the `versionCode` in the file. Play
  uses the same text.

## Alternatives

- **Product flavors (`play`, `fdroid`):** the usual Android way to build
  different variants, but changes task names and APK paths for the
  reproducible build and the F-Droid recipe, for a single number.
- **Separate versionCode in a second file:** two numbers to keep in step by
  hand on every release.

## Consequences

- F-Droid's update check and reproducible build read the file unchanged.
- A Play install is updated by OpenWrist as soon as the F-Droid build of the
  same version is out. Before that, Play may update the app itself; both
  builds are equal, so it does not matter which store wins.
- `versionCode` 1 (0.1.0) was uploaded to Play before this decision, so
  even/odd only applies from 0.1.1 on.
- *Assumption, not verified:* on Android 14 and later, Google Play may claim
  update ownership of apps it installed. Then OpenWrist's update of itself
  needs one extra confirmation by the user.
