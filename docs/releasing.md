# Releasing Nuru

Official downloads are published on the repository **Releases** page. Every
version gets its own release (for example **Nuru v0.1.0**) with a signed APK
named `Nuru-v<version>.apk` plus a `.sha256` checksum file. Older releases stay
listed, so users can always download a previous version.

The [Release workflow](../.github/workflows/release.yml) builds and publishes
a release automatically. You never upload an APK by hand.

## One-time setup: release signing key

Android only installs an update over an existing app when both APKs are signed
with the same key, so Nuru needs one permanent release keystore. Create it
once, back it up somewhere safe (losing it means users must uninstall before
installing future versions), and never commit it to the repository.

```bash
keytool -genkeypair -v \
  -keystore nuru-release.jks \
  -alias nuru \
  -keyalg RSA -keysize 2048 -validity 10000
```

Then add these repository secrets under **Settings → Secrets and variables →
Actions**:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64 of the keystore file: `base64 -w0 nuru-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password chosen above |
| `ANDROID_KEY_ALIAS` | Key alias, for example `nuru` |
| `ANDROID_KEY_PASSWORD` | Key password chosen above |

If any secret is missing, the workflow publishes a **test-signed pre-release**
instead, so forks can verify the full release flow and download
`Nuru-v<version>.apk` from Releases. Test-signed APKs use a throwaway key
generated during the run: they install fine, but cannot update an officially
signed install (or vice versa), so official releases still need the secrets
above.

## Publishing a new version

1. Bump the version in `app/build.gradle.kts`:
   - `versionName` — the user-facing version, for example `"0.2.0"`.
   - `versionCode` — increase by at least 1 every release, for example `2`.
2. Merge that change to `main`.
3. Create the release tag. Either way works:
   - **Git:** `git tag v0.2.0 && git push origin v0.2.0`
   - **GitHub UI:** **Actions → Release → Run workflow**, enter `0.2.0`, and
     optionally mark it as a pre-release.
4. The workflow verifies the tag matches `versionName`, runs the Rust and
   Kotlin tests, builds the signed release APK, checks the native libraries
   and signature, and publishes **Nuru v0.2.0** with `Nuru-v0.2.0.apk`,
   its checksum, and automatically generated release notes.

The new release becomes the **Latest** release; previous versions remain
available below it on the Releases page.

## Notes

- Tag format is `v<versionName>`, for example `v0.1.0`. A tag that does not
  match `versionName` fails the workflow instead of publishing a mislabeled
  APK.
- Re-running the workflow for an existing version refreshes that release's
  files; it does not create a duplicate release.
- The **Android Build** workflow still runs on every push and pull request
  for testing, and uploads a `Nuru-dev.apk` Actions artifact. That artifact is
  for development only — users should download from Releases.
