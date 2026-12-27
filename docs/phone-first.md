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

1. On the completed **Android Build** run page, scroll to **Artifacts**.
2. Download `nuru-debug-apk`. If the button is not visible in the mobile browser,
   enable **Desktop site** in the browser menu.
3. Extract the downloaded zip using the phone's Files app.
4. Open `app-debug.apk` to install. If prompted, allow the browser/Files app to
   install unknown apps in Android Settings.
5. The app is named **Nuru** with package id `com.nuru.app`.

Artifacts expire after 30 days; rerun the workflow to produce a fresh APK.

## 4. Committing through the web editor

- Use a descriptive branch name such as `m1-foundation` or `fix/native-linker`.
- Commit messages should describe the change and affected area, for example
  `M1: add navigation shell`.
- Open a pull request to trigger checks before merging to `main`.
