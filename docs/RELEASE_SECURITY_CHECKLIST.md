# Release security checklist

Use this checklist for each release. Record results and tool versions; an unrun item is not a pass.

## Source and dependencies

- [ ] Review `git diff`, release notes, and generated source for accidental secrets or unrelated files.
- [ ] Inspect Gradle plugins and repositories in root/app Gradle files.
- [ ] Review `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` for unexpected libraries and versions.
- [ ] Run an approved dependency vulnerability scanner (for example, configured OWASP Dependency-Check or OSV tooling) and record its database/date. No such scanner is currently configured in this project.
- [ ] Run Android Lint and review every new warning.
- [ ] Run project tests and static analysis available in CI; record tools that are not configured.

## Android surface and data

- [ ] Review manifest permissions, service declarations, and every `android:exported` component.
- [ ] Confirm backup/data-extraction rules remain appropriate for stored preferences.
- [ ] Check that no unnecessary network permission, SDK, analytics, or background component was introduced.
- [ ] Inspect logs for credentials, track/artist data, raw media IDs, or notification contents.
- [ ] Confirm shared preferences contain only intended settings and aggregate values.

## Build and package

- [ ] Run `./gradlew assembleDebug`, `./gradlew assembleRelease`, `./gradlew lint`, and `./gradlew test`.
- [ ] Confirm release signing configuration and inspect the APK certificate with `apksigner verify --print-certs`.
- [ ] Generate and verify a SHA-256 checksum for the release APK.
- [ ] Confirm application ID, version code/name, permissions, and APK contents using `apkanalyzer` or equivalent.

## Device validation

- [ ] Install/update without clearing app data and launch on a physical device.
- [ ] Verify permission status, notification visibility, normal playback, ad transitions, counter, access revocation, and recovery behavior.
- [ ] Capture real screenshots and review clipping, accessibility, font scaling, and scrolling.
- [ ] Review filtered Logcat for crashes, exceptions, and sensitive output.

Do not describe the app as vulnerability-free. Record unresolved findings and tested device/API details with the release.

## Publishing procedure

1. Choose a version that does not already exist as a Git tag or GitHub Release. Update `versionCode`, `versionName`, and this changelog.
2. Keep `keystore.properties` and the existing release keystore local and ignored. Build `assembleRelease`, verify the APK signature and application ID, and prepare a SHA-256 checksum.
3. Commit source and documentation only. Do not commit APKs, signing material, or local configuration.
4. Create the version tag and push the commit and tag using Git.
5. In the GitHub website, create a release for that tag and attach the signed APK as `Muteora.apk` plus `SHA256SUMS.txt`. Confirm the published release and asset URL.
6. The README's Shields.io badge counts the `Muteora.apk` asset downloads from the latest GitHub Release.

The tag CI workflow builds and uploads a debug APK as a workflow artifact. It does not publish a release or create an APK release asset.
