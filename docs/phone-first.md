# Phone-first guide (GitHub web + Actions)

This project is designed to be edited and built from a phone without a local
computer.

## 1. Editing files

1. Open the repository in a mobile browser or the GitHub mobile app.
2. For small edits, use the pencil icon on a file and commit directly to a
   feature branch (recommended) or `main`.
3. For multi-file changes, use "Add file → Create new file" and include the full
   path (for example `app/src/main/java/com/nuru/app/HomeScreen.kt`). GitHub
   creates intermediate folders automatically.
4. Prefer a dedicated editor app for large Rust/Kotlin refactors; phone browsers
   are fine for docs, configuration, and focused fixes.
5. Never paste keystores, passwords, or API keys into repository files.

## 2. Running a build

1. Go to **Actions**.
2. Select **Android Build**.
3. Tap **Run workflow**, choose the branch, and confirm.
4. Open the new run to view logs. Rust checks, Kotlin unit tests, and the debug
   APK build run in one job.

**Rust Check** runs automatically when Rust workflow files change, and can also
be started manually from the Actions tab.

## 3. Downloading and installing the APK

Official builds live on the repository **Releases** page:

1. Open **Releases** and pick the latest version, for example **Nuru v0.1.0**
   (older versions are listed below it).
2. Download `Nuru-v0.1.0.apk`.
3. Open the APK to install. If prompted, allow the browser/Files app to
   install unknown apps in Android Settings.
4. The app is named **Nuru** with package id `com.nuru.app`.

For a development build instead, open a completed **Android Build** run,
scroll to **Artifacts**, and download `Nuru-dev` (contains `Nuru-dev.apk`).
Artifacts expire after 30 days; rerun the workflow to produce a fresh one.
See [`releasing.md`](releasing.md) for how official releases are published.

## 4. Committing through the web editor

- Use a descriptive branch name such as `m1-foundation` or `fix/native-linker`.
- Commit messages should describe the change and affected area, for example
  `M1: add navigation shell`.
- Open a pull request to trigger checks before merging to `main`.
