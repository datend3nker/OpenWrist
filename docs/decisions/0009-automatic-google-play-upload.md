# 0009: Upload releases to Google Play automatically

- **Status:** proposed
- **Date:** 2026-12-15

## Context

The app exists in the Play Console with Play App Signing, and the first
bundle was uploaded by hand. Building, signing and uploading each further
release by hand is slow and easy to get wrong (wrong key, version not bumped,
changelog missing).

## Decision

Pushing a version tag (`v0.2.0`) starts the GitHub Actions workflow
[`release.yml`](../../.github/workflows/release.yml). It:

1. checks that the tag matches `versionName` and that the English changelog
   for `versionCode` exists,
2. runs `ktlintCheck detekt test` and builds the bundle signed with the
   **upload key** (ADR 0007), never the app signing key,
3. uploads the bundle, the R8 mapping file and the changelogs from
   `fastlane/metadata` to the **internal testing** track.

Promoting a release to production stays a manual step in the Play Console.

The upload uses the action
[r0adkll/upload-google-play](https://github.com/r0adkll/upload-google-play)
(MIT), pinned to a commit because it receives the service account key.

## Alternatives

- **fastlane supply:** could also sync the store listing, but needs Ruby and a
  Gemfile. The listing changes rarely and can be edited in the Console.
- **Upload straight to production:** a broken build would reach every user.
- **Keep uploading by hand:** see Context.

## Consequences

- The upload key and a Play service account key are stored as GitHub
  secrets. Anyone who can push a `v*` tag can publish to internal testing.
- A tag can only be released once: Play rejects a `versionCode` it has
  already seen, so a failed release after a successful upload needs a new
  version.
- The store listing (texts, screenshots) is not synced; it is still edited in
  the Play Console.
