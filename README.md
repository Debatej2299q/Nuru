# Nuru

Nuru is a lightweight, native Android reading platform for manga, webtoons,
novels, and PDFs. The app is built with Kotlin and Jetpack Compose, backed by a
modular Rust native core for performance- and memory-sensitive processing.

Current status: **Milestone 1 — Project Foundation**. No reader engines or
library features are implemented yet. The app shell, navigation, Room schema,
DataStore preferences, and native build/bridge health check are in place.

See [`docs/architecture-plan.md`](docs/architecture-plan.md) for the full
architecture and roadmap.

## Download

Official signed APKs are published on the
[Releases page](https://github.com/Debatej2299q/Nuru/releases). Download
`Nuru-v<version>.apk` from the latest release and open it on your Android
phone to install. Older versions remain available on the same page.

## Project layout

- `app/` — Kotlin Android application (Compose, Material 3, Navigation, Room,
  DataStore, Coil, native bridge gateway).
- `rust-core/` — Cargo workspace with `common`, `image-engine`,
  `archive-engine`, `cache-engine`, `download-engine`, `processing-engine`,
  `search-engine`, `file-engine`, and `bridge` crates.
- `.github/workflows/` — `android-build.yml`, `rust-check.yml`, and
  `release.yml` (publishes signed APKs to GitHub Releases).
- `docs/` — architecture plan and decisions.

## Local build

Requirements: JDK 17, Android SDK with platform 35, build-tools 35.0.0, NDK
27.2.12479018, and Rust 1.100.0 with the `aarch64-linux-android` and
`x86_64-linux-android` targets.

```bash
# Rust checks
cd rust-core
cargo test --workspace --locked

# Android unit tests + debug APK (builds Rust .so files for arm64-v8a + x86_64)
cd ..
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Optional ABI override:

```bash
./gradlew :app:assembleDebug -Pnuru.abis=arm64-v8a
```

Supported ABI names: `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`.

Gradle invokes Cargo directly and passes the NDK clang linkers for each target,
so no `cargo-ndk` installation is required. Generated libraries are placed in
`app/build/generated/rustJniLibs/<variant>/<abi>/libnuru_core.so`.

## Releases

Pushing a version tag (for example `v0.1.0`) — or running the **Release**
workflow manually from the Actions tab — builds the signed release APK and
publishes it as a GitHub Release named **Nuru v0.1.0** with
`Nuru-v0.1.0.apk` attached. Each new version becomes the latest release and
older versions stay available. See [`docs/releasing.md`](docs/releasing.md)
for the one-time signing setup and the version-bump steps.

## Phone-first development

1. Edit files through GitHub mobile web/app (or desktop mode on a phone browser)
   and commit to a branch or `main`.
2. Open the repository **Actions** tab → **Android Build** → **Run workflow**
   to test a build, or download the official APK from **Releases**.
3. Installing an APK from a browser or files app may require enabling
   "Install unknown apps" for that app.

Release signing secrets stay in GitHub Secrets and are never committed. See
[`docs/phone-first.md`](docs/phone-first.md) for a step-by-step phone guide.
