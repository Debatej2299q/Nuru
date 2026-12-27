# Nuru — Architecture & Implementation Plan

Status: **Proposed — awaiting owner approval**
Scope: Universal Reading Platform (manga, webtoon, novels, PDF) on Android.
No application code has been generated yet.

---

## 1. Updated Kotlin + Rust Architecture

### 1.1 Ownership boundary

| Layer | Language | Owns | Must not own |
|---|---|---|---|
| Presentation | Kotlin / Compose | Screens, navigation, state holders, reader gestures, theming, Material 3 UI | Image decoding loops, archive parsing, heavy file I/O |
| Application / Domain | Kotlin | Use cases, repository interfaces, reading session rules, extension lifecycle, permissions, notifications, download scheduling | Native memory management, CPU-heavy transforms |
| Data | Kotlin | Room (source of truth), DataStore, SAF access, repositories, cache policy configuration | Raw image/archive processing |
| Native bridge | Kotlin + Rust | Stable typed facade, job handles, cancellation, progress events, error mapping | Feature UI, Room access |
| Native core | Rust | Image transforms, archive indexing/extraction, byte-bounded cache, concurrent transfers, parsing/normalization, local search index, hashing/verification | Android lifecycle, UI, user database, extension sandboxing |

Rust is introduced only where it has a measurable advantage: bounded-memory image work, random-access archive handling, cache/transfer concurrency, parsing/indexing, and checksums. Simple CRUD, preferences, navigation, and Android APIs stay in Kotlin.

### 1.2 Runtime architecture

```
┌──────────────────────────── Android app (Kotlin) ────────────────────────────┐
│  Compose UI + Navigation + ViewModels                                       │
│  Domain: models, use cases, repository interfaces                            │
│  Data: Room • DataStore • SAF storage • repositories • extensions • downloads│
│  NativeGateway (interface)                                                   │
│    ├─ UniFfiNativeGateway (JNI/UniFFI generated bindings + adapters)         │
│    └─ KotlinFallbackGateway (degraded mode, no native library required)      │
└───────────────────────────────────┬──────────────────────────────────────────┘
                                    │ Stable typed facade (suspend + Flow)
┌───────────────────────────────────▼──────────────────────────────────────────┐
│  Rust core (rust-core workspace)                                             │
│  bridge facade + job registry + bounded scheduler + panic boundary           │
│    image-engine │ archive-engine │ cache-engine │ download-engine            │
│    processing-engine │ search-engine │ file-engine │ common                  │
└──────────────────────────────────────────────────────────────────────────────┘
```

Key rules:
- UI never calls native code directly; it talks to use cases/repositories, which use `NativeGateway`.
- Rust engines are pure libraries with no Android dependency; only `bridge` knows about FFI/Android logging.
- No circular crate dependencies: `bridge → engines → common`; engines share `common` types only.
- Every native feature has a capability check and a Kotlin fallback where practical, so a missing/failed native library never prevents the app from opening the library.
- Extension JavaScript runs in a restricted runtime managed by Kotlin. Extensions never get raw FFI access. Rust is used only for untrusted-package validation/parsing, not as a security sandbox.

---

## 2. Complete Project Directory Structure

```
Nuru/
├── README.md
├── docs/
│   ├── architecture-plan.md
│   ├── decisions/                 # ADRs as decisions are confirmed
│   └── benchmarks/                # generated benchmark reports
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/
│       │   └── java/com/nuru/app/
│       │       ├── NuruApplication.kt
│       │       ├── MainActivity.kt
│       │       ├── navigation/
│       │       ├── ui/                    # theme, shared components
│       │       ├── home/
│       │       ├── library/
│       │       ├── discovery/
│       │       ├── reader/
│       │       │   ├── manga/
│       │       │   ├── webtoon/
│       │       │   ├── novel/
│       │       │   └── pdf/
│       │       ├── extensions/
│       │       ├── downloads/
│       │       ├── settings/
│       │       ├── domain/
│       │       │   ├── model/
│       │       │   ├── repository/
│       │       │   └── usecase/
│       │       ├── data/
│       │       │   ├── local/             # Room DB, entities, DAOs, migrations
│       │       │   ├── preferences/       # DataStore
│       │       │   ├── storage/           # SAF, app-private paths
│       │       │   ├── repository/
│       │       │   └── extension/         # runtime, manifest, permissions
│       │       ├── nativebridge/          # gateway interface, adapters, fallback
│       │       └── core/                  # AppContainer, dispatchers, logging
│       ├── test/                          # JVM unit tests
│       └── androidTest/                   # instrumented + bridge integration tests
├── rust-core/
│   ├── Cargo.toml                         # workspace
│   ├── Cargo.lock
│   ├── rust-toolchain.toml
│   ├── crates/
│   │   ├── common/                        # shared types, errors, config, job IDs
│   │   ├── image-engine/
│   │   ├── archive-engine/
│   │   ├── cache-engine/
│   │   ├── download-engine/
│   │   ├── processing-engine/
│   │   ├── search-engine/
│   │   ├── file-engine/
│   │   └── bridge/                        # UniFFI facade, runtime, handles
│   └── tests/                             # cross-engine integration tests
└── .github/
    └── workflows/
        ├── android-build.yml
        ├── rust-check.yml
        └── perf-benchmark.yml             # manual / scheduled later
```

Notes:
- Milestone 1 uses a single `:app` Gradle module with package boundaries above. Splitting features into Gradle modules is optional later and requires a measured build-time justification.
- `app/build/generated/rustJniLibs/<variant>/<abi>/libnuru_core.so` is generated output and is not committed.
- Android private files, cache, and downloads are the only directories Rust is allowed to access; SAF streams are handled by Kotlin and copied to app-private files when Rust needs a path.

---

## 3. Rust Crate Dependency Plan

| Crate | Responsibility | Proposed key dependencies | Android / risk notes |
|---|---|---|---|
| `common` | IDs, limits, progress, cancellation token, error codes, shared serde models | `serde`, `thiserror`, `parking_lot` | No Android APIs; host-testable |
| `image-engine` | Decode, resize, orient, encode thumbnails/transforms; bounded memory | `image` (minimal features: png/jpeg/webp/gif), `fast_image_resize`, optional `zune-jpeg` spike, `sha2` | Prefer pure Rust first; image crate limits + pixel budgets enforced; no full-resolution decode of all pages |
| `archive-engine` | CBZ/ZIP and CBR/RAR indexing, lazy entry extraction, corruption checks | `zip` with pure-Rust deflate (`flate2` rust backend), `unrar` (C++ vendored) for CBR, `memchr`, `thiserror` | CBR is the biggest Android/NDK + license risk; validate NDK build and license in M2/M3; failure isolated per book |
| `cache-engine` | Content-addressed cache keys, disk LRU, eviction, duplicate detection, disposal | `sha2` or `blake3`, `tempfile`, `walkdir`, `parking_lot` | Cache manifest is disposable derived data, never user data; rebuild by scan if corrupted |
| `download-engine` | Queued concurrent downloads, retries, resume, checksum, progress, cancel | `tokio` (bounded runtime), `reqwest` with `rustls` (ring provider; no OpenSSL), `sha2`, `tempfile`, `url` | Kotlin owns WorkManager scheduling/notifications; Rust executes transfer jobs. Respect per-host concurrency/rate limits and Retry-After |
| `processing-engine` | Metadata parsing/normalization, EPUB/HTML/XML/JSON parsing, validation | `serde`, `serde_json`, `quick-xml` or `roxmltree`, `scraper`/`html5ever` only if needed, `encoding_rs`, `regex`, `unicode-normalization`, `url` | All input-size bounded; malformed input returns errors, never panics |
| `search-engine` | Normalized title indexing, prefix/fuzzy/token matching, incremental updates | `unicode-normalization`, `unicode-segmentation`, `memchr`, optional lightweight bitmap crate; custom index before considering heavy engines | Derived, rebuildable index; Room remains source of truth; no SQLite in Rust |
| `file-engine` | Hashing, safe atomic writes/renames, verification, disk usage, temp management | `sha2`, `blake3`, `walkdir`, `tempfile` | Path canonicalization and allow-list roots; avoid mmap until measured safe |
| `bridge` | Stable FFI facade, job registry, runtime setup, progress callbacks, panic barrier | `uniffi`, `thiserror`, `tokio`, `tracing`, target-specific `android_logger` | Only crate exposing FFI; all entry points wrapped with `catch_unwind` |

Dev-only: `criterion` (host microbenchmarks), `tempfile`, `proptest`/`assert_fs` for archive/image edge cases.

Deliberate exclusions:
- No OpenSSL, no heavy search server, no embedded SQLite in Rust, no `rayon` default global pool coupled with Tokio without a global bound.
- Add a dependency only after checking Android cross-compilation and license.

---

## 4. Kotlin–Rust Bridge Design

### 4.1 Binding evaluation: UniFFI vs JNI

| Criterion | UniFFI | Raw JNI |
|---|---|---|
| Type/error safety | Generated Kotlin types and errors | Manual signatures, easy mismatch |
| Maintenance | Interface definition in Rust, generated bindings | Handwritten `extern "C"` + JNI glue |
| Async / coroutines | Supported async bindings with coroutine integration; verify exact version/feature in M2 | Manual callbacks/threads |
| Hot-path control | Good with coarse-grained APIs; large data via files | Maximum control, direct ByteBuffer possible if ever needed |
| Build complexity | Extra codegen/cargo step, still uses JNI under the hood | Simpler toolchain, more hand-written code |

**Recommendation:** Use **UniFFI** as the primary facade with coarse-grained, path/batch-oriented APIs, backed by a bounded Tokio runtime on Android. Milestone 2 includes a short go/no-go spike (latency, cancellation, binary size, async behavior). **JNI remains the escape hatch** only for a measured hot path (for example direct buffer transfer), hidden behind the same Kotlin `NativeGateway` interface. The interface is designed so binding choice does not leak into domain/data code.

### 4.2 Facade design (illustrative API surface, not final code)

Kotlin side:
- `NativeGateway` interface with `suspend` functions returning domain results and `Flow<NativeEvent>` for progress.
- `isAvailable()` / `capabilities()` checked at startup; `UnsatisfiedLinkError` caught and native features disabled.
- `Closeable` wrappers for handles; `UseCase`/ViewModel owns lifecycle with structured concurrency.
- All calls run off the main thread on a dedicated bounded dispatcher; coroutine cancellation triggers explicit native cancellation in `finally`.

Representative operations:

| Area | Operations | Shape |
|---|---|---|
| Diagnostics | `healthCheck()`, `capabilities()`, `setMemoryPressure(level)` | Small sync/async calls |
| Image | `processImage(request)`, `processImageBatch(requests)` | Request includes input path, max dimensions/pixels, transform, output path/cache key |
| Archive | `archiveOpen(path)`, `archiveList(handle, offset, limit)`, `archiveExtract(handle, entryId, options)`, `archiveClose(handle)` | Handle-based, paginated, lazy extraction |
| Cache | `cacheConfigure(limits)`, `cacheStats()`, `cacheEvict(policy)`, `cacheClear()` | Limits in bytes; called on startup, settings changes, memory pressure |
| Download | `downloadEnqueue(request)`, `downloadPause(jobId)`, `downloadResume(jobId)`, `downloadCancel(jobId)`, `downloadStatus(jobId)` | Job handles + throttled event stream |
| Processing | `parseMetadata(request)`, `normalizeMetadata(input)`, `validateFile(path)` | Bounded input/output |
| Search | `searchRebuild(snapshotBatch)`, `searchUpsert(records)`, `searchRemove(ids)`, `searchQuery(query, filters, limit, offset)` | Batched updates; Room remains authoritative |
| Files | `fileHash(path)`, `fileVerify(path, expected)`, `fileCleanupTemp(scope)` | Path-allow-listed |

### 4.3 Avoiding JNI overhead and blocking
- Coarse-grained calls: open an archive once, then request entries/pages by handle; batch thumbnail/metadata requests; never call per-pixel or per-entry across FFI.
- Large image/page payloads travel as **app-private file paths** (Rust writes cache output, Kotlin/Coil loads it). `ByteArray` only for small results; direct buffers only if a benchmark proves a need.
- Progress callbacks are coalesced/throttled in Rust (for example max ~4–10 events/sec per job, plus terminal event) and surfaced as `Flow` with `conflate()`.
- Default bounded runtime: fixed async worker count, CPU work limited by a semaphore/bounded pool (`min(available cores, configured max)`), decode concurrency configurable and small by default.

### 4.4 Cancellation, lifecycle, errors
- Each long operation gets a job/operation ID and cooperative cancellation token; Kotlin cancellation (`CancellationException`) calls `cancelJob(id)` in `finally`. Engines check cancellation between entries, tiles, chunks, and retry waits.
- Job handles are closed explicitly. Rust registry uses `Arc` + bounds; Kotlin wrappers implement `Closeable`; leak tests open/close hundreds of handles.
- Error model: flat, stable `NativeError` with `code`, `message`, `retryable`; Kotlin maps to sealed exceptions. Codes include:
  `INVALID_ARGUMENT`, `NOT_FOUND`, `IO`, `PERMISSION_DENIED`, `CORRUPT_ARCHIVE`, `UNSUPPORTED_FORMAT`, `LIMIT_EXCEEDED`, `CANCELLED`, `NETWORK`, `HTTP`, `TIMEOUT`, `CHECKSUM_MISMATCH`, `BUSY`, `INTERNAL`, `PANIC`.
- All FFI entry points use `catch_unwind`; panics become `PANIC` errors and are logged, never unwound across FFI. `panic = "unwind"` in profiles to allow catching. No `unwrap()` on untrusted/user inputs.
- Extensions and external input are treated as untrusted: path traversal checks, entry-count/size/decompression-ratio limits, max pixels, XML/HTML size limits.

### 4.5 Degraded mode
If native loading or an operation fails, Kotlin fallback handles essential paths: `BitmapFactory` for basic image decode/resize, `ZipFile/ZipInputStream` for CBZ, OkHttp for downloads, Room FTS/basic matching for search. UI shows a clear diagnostic in Settings. CBR/advanced transforms may be unavailable in degraded mode rather than crashing.

---

## 5. Database Architecture (Room + DataStore)

Room is the single source of truth for application and user data. Rust never opens the Room database.

Core tables (initial proposal; refined in M1):
- `books`: id, title, normalizedTitle, author, description, coverCacheKey, sourceType (LOCAL/EXTENSION), sourceId/extensionId, language, status, metadataJson, createdAt, updatedAt, lastReadAt, archived.
- `chapters`: id, bookId (FK, indexed), title, chapterNumber/index, sourceUrl or local locator (`archiveEntry`/file path), pageCount, publishedAt, read state.
- `reading_progress`: bookId (PK/FK), chapterId, pageIndex, scrollOffset/zoom, updatedAt (one current position per book; optional history table later if needed).
- `bookmarks`: id, bookId, chapterId, pageIndex, note, createdAt, unique index on (chapterId,pageIndex) where appropriate.
- `collections` + `collection_books`: many-to-many join with addedAt.
- `extensions`: id, packageId (unique), name, version, installPath, manifestJson, checksum, enabled, repoId, installedAt/updatedAt.
- `extension_repos`: id, url, name, lastFetchedAt, etag/etag-like metadata.
- `extension_permissions`: extensionId + permission (auditable, queryable) or normalized manifest permissions.
- `downloads`: id, bookId, chapterId, sourceUrl, status, bytesDownloaded, totalBytes, targetPath, tempPath, checksum, errorCode, createdAt, updatedAt.

Design rules:
- Foreign keys + cascade where appropriate; explicit indices on FK and sort/filter columns.
- Schema exported to `schemas/`; every migration has a test; destructive migration is forbidden in release.
- DAOs expose `Flow` queries and paging for large library lists; hashing/normalization heavy work delegated to Rust after read, then results written back through Room.
- Preferences (reader mode, direction, theme, preload window, cache limits, extension repo settings) live in **DataStore**, not Room.
- Search: Room/queries remain authoritative for metadata and library records. Rust maintains a **derived** search index built from a Room snapshot and updated in batches on insert/update/delete. The index carries a version/epoch; if stale or incompatible, Kotlin rebuilds it from Room. It is never the only copy of user data.
- Cache: Rust cache manifest is disposable derived metadata (rebuildable from files); not part of Room's authoritative data. Optional diagnostic stats can be exposed without duplicating records.
- SAF: Kotlin requests persistent URI permissions and copies/streams selected files into app-private storage when native engines need paths; original URIs are recorded in Room for display/re-import.

---

## 6. Android NDK and Cargo Build Configuration

### 6.1 Toolchain to pin
- JDK 17 (or 21 only if the chosen AGP requires it; pin one in CI).
- Gradle Wrapper committed; AGP + Kotlin 2.x + Compose compiler plugin compatible versions in `gradle/libs.versions.toml`.
- Compose BOM + Material 3; Navigation Compose; Room + KSP; DataStore; Coil.
- Android SDK compile/target aligned with current stable (for example API 35/36 at implementation time).
- **minSdk proposal: 26** (Android 8.0). Rationale: modern APIs, broad device coverage, fewer legacy native/JS runtime issues. Confirm whether Android 7 (API 24) devices must be supported before locking native dependencies.
- NDK pinned (for example r27c LTS, exact version verified with AGP), Rust stable pinned in `rust-toolchain.toml`, `cargo-ndk` pinned in CI.
- Android 15+ 16 KB page-size compatibility: use NDK linker flags for 16 KB max page size and verify with `llvm-readelf -l` in CI.

### 6.2 ABI strategy
- Release default: `arm64-v8a` (primary real devices).
- Debug/emulator: `x86_64` included for testing.
- `armeabi-v7a`: optional, controlled by a Gradle property, off by default to keep APK size down unless low-end 32-bit device support is required. CI can build/test it on demand.
- Rust built only for the enabled ABIs; APK contains matching `.so` files in the selected variant.

### 6.3 Gradle ↔ Cargo integration
- Workspace `rust-core/Cargo.toml` with resolver = 2 and shared workspace dependencies.
- Cargo profiles: separate debug and release outputs. Release: LTO thin, codegen-units 1, strip symbols, `panic = "unwind"` (panic barrier), size/perf tuning per crate validated by benchmarks.
- Gradle custom Gradle tasks (Kotlin DSL) invoking `cargo ndk` with explicit `-t` ABI targets, `-o app/build/generated/rustJniLibs/<variant>`, `--manifest-path rust-core/Cargo.toml`, `--locked`, and the correct profile.
- `ANDROID_NDK_HOME` resolved from the Android SDK/NDK configured in Gradle (and env in CI); no machine-specific hardcoded paths.
- Task inputs/outputs declared (`rust-core/**`, `Cargo.lock`, toolchain, ABI list, profile) for Gradle up-to-date checks and build cache. `preBuild`/variant task depends on the matching native task.
- Generated jniLibs directory added to the variant source set so `libnuru_core.so` is packaged automatically. Verify packaging with `unzip -l`/APK analyzer in CI.
- Debug and release native builds never share output directories.
- Native library name and package stable: `libnuru_core.so`; Kotlin loads via `System.loadLibrary("nuru_core")` inside a guarded loader.

### 6.4 Compatibility verification
Every Rust dependency must be checked for Android cross-compilation and licensing in M2 (especially CBR/unrar and TLS). Do not assume desktop-only crates work on Android. Host tests run on Linux; Android builds and integration tests run against actual `.so` outputs. Clean build from a fresh checkout must succeed locally and in CI.

---

## 7. GitHub Actions Strategy

Workflows:
1. **`rust-check.yml`** (on PR/push touching `rust-core/**` or itself):
   - Checkout; install pinned Rust toolchain and targets (`aarch64-linux-android`, `x86_64-linux-android`, optional `armv7-linux-androideabi`).
   - Cache Cargo; `cargo fmt --check`, `cargo clippy --workspace --all-targets -- -D warnings`, host `cargo test --workspace`.
   - Install NDK via Android SDK setup and run `cargo ndk` check/build for enabled ABIs to catch Android-only compile errors early.
2. **`android-build.yml`** (on PR/push, `workflow_dispatch`):
   - Checkout; JDK setup; Android SDK + required platform/build-tools + pinned NDK; Rust toolchain + Android targets + `cargo-ndk`; Gradle and Cargo caching.
   - Build Rust core for selected ABIs (via Gradle task or explicit step), run Kotlin JVM unit tests, run Rust tests where not duplicated, build debug APK (`assembleDebug`).
   - Optionally assemble release unsigned (signing secrets not required for CI debug build), run lint if stable.
   - Verify `.so` presence/ABI alignment/16 KB page alignment; upload APK as artifact with clear name (for example `nuru-debug-apk`) and short retention.
   - Concurrency group cancels superseded runs; least-privilege permissions.
3. **`perf-benchmark.yml`** (manual/scheduled, added in M7): runs instrumented macrobenchmarks/microbenchmarks on an emulator or self-hosted device where practical, publishes reports as artifacts.

Phone-first workflow instructions (to include in README after approval):
- Edit/create files from GitHub mobile web or desktop mode; commit to a feature branch or `main`.
- Run workflow from Actions tab → workflow → **Run workflow** (`workflow_dispatch`).
- Download APK artifact from the run page using a mobile browser in desktop mode (GitHub mobile app support for artifact download varies); unzip artifact, install APK allowing install from browser/files app.
- Small phone-screen editing is best limited to docs/config; native/Rust refactors should be done in a capable editor or through carefully scoped commits.
- Release signing material lives only in GitHub Secrets, never in the repo.

---

## 8. Memory and Performance Benchmarking Strategy

Rules: measure before and after; never claim Rust is faster without numbers. Benchmarks run on release builds with a fixed device profile and fixed corpus.

Test corpus:
- Sample CBZ/CBR archives (small and large page counts, corrupt samples, deep/odd paths).
- High-resolution PNG/JPEG/WebP pages, very tall webtoon strips.
- EPUB/novels and PDFs.
- Synthetic libraries (1k / 10k / 100k metadata records) for search indexing.

Metrics and tools:
- Microbenchmarks: Criterion on host for pure Rust algorithms; on-device Kotlin/JNI bridge microbenchmarks (AndroidX Benchmark) for FFI latency, image decode/resize, archive list/extract, cache hit/eviction, download bookkeeping, search query.
- Macrobenchmarks: startup, library scroll jank/frame timing, chapter open time, page turn/scroll, via Macrobenchmark + Baseline Profiles and Perfetto traces.
- Memory: PSS/native RSS via `dumpsys meminfo`/Android Profiler, peak allocation during large page/archive processing, repeated open/close leak checks, cancellation under memory pressure, `onTrimMemory` behavior.
- CPU/battery: Perfetto/CPU time and Batterystats/energy profiling on background downloads and indexing.
- APK/installed size: per-ABI `.so` sizes, APK analyzer, R8/resource shrinking effects.
- Comparison matrix: Kotlin baseline vs Rust for image decode/resize, CBZ indexing/extraction, search normalization/query, file hashing; keep Rust only where it wins or materially improves bounds/cancellation.

Acceptance guards:
- Configurable hard limits: max decode pixels, max concurrent decodes, preload window, cache bytes (memory/disk), thread counts; test that limits are enforced.
- Chapter switch cancels previous work and drops stale results; no unbounded task queues.
- Performance regression thresholds in CI/nightly reports; benchmark outputs stored as artifacts/docs.
- No performance optimization is merged without a before/after measurement on the same corpus/device.

---

## 9. Development Milestone Plan

Milestone 1 — Project Foundation
- Create Gradle Kotlin DSL project, wrapper, version catalog, Compose/Material 3, Navigation shell, Room database scaffolding, DataStore, manual AppContainer.
- Create Rust workspace with all crates as minimal compiled modules, `bridge` `healthCheck` facade, toolchain pin.
- Add Gradle `cargo ndk` integration producing debug/release `.so` per enabled ABI; verify APK packaging; add foundational CI workflows.
- Exit: clean GitHub Actions build uploads debug APK; empty app navigates; Room/DataStore tests pass; Rust workspace tests/checks pass.

Milestone 2 — Rust Integration
- Implement stable bridge facade, job registry, cancellation, progress events, error codes, panic barrier, memory-pressure hooks.
- UniFFI vs JNI spike with measurable latency/size/cancellation results; lock choice behind `NativeGateway`.
- Add basic image, archive (ZIP), file verification and metadata processing calls; integration tests on Android; fallback gateway and diagnostics.
- Validate CBR and TLS crates cross-compile on Android before committing to them.
- Exit: on-device integration tests cover success, cancellation, corrupt input, panic/error mapping, leak loop, degraded mode.

Milestone 3 — Reader Engine
- Manga paged reader, webtoon vertical reader, novel reader, PDF reader (PDF via Android `PdfRenderer` with local file handling; Rust for image/archive support where measured).
- Image decode/resize/thumbnail pipeline, CBZ/CBR archive access, EPUB extraction/parsing, bounded preload, chapter-change cancellation, cache integration.
- Exit: smooth scrolling/page turns on test devices, measured memory within bounds, corrupt file handling, reader progress persistence.

Milestone 4 — Library
- Local library import via SAF, books/chapters, reading progress, bookmarks, collections, search index sync with Room, filtering/sorting, cover cache.
- Exit: repository/DAO/navigation/lifecycle tests; large library search responsiveness measured.

Milestone 5 — Extension Ecosystem
- Repository manager, extension index/fetch, manifest validation/checksum, installation/update, permission UI/management, restricted JS runtime, diagnostics.
- Exit: untrusted manifest/package tests, permission enforcement tests, extension lifecycle tests; extensions cannot access native FFI directly.

Milestone 6 — Discovery
- Source APIs, unified search, metadata matching/normalization, recommendations via controlled network layer; Rust assists parsing/matching where beneficial.
- Exit: network failure/rate-limit handling, matching benchmarks, no blocking of UI.

Milestone 7 — Performance
- Download engine integration with WorkManager orchestration, cache tuning, memory-pressure eviction, profiling, baseline profiles, macrobenchmarks, native-vs-Kotlin comparison report, battery optimization.
- Exit: documented benchmark report with before/after numbers and enforced budgets.

Milestone 8 — Release
- Full test pass, security audit (path traversal, archive bombs, extension sandbox, network policy), R8/shrinking, APK size optimization, release signing via secrets, release workflow, documentation and phone-friendly guide.
- Exit: signed/verified release build from CI, audit checklist complete, user documentation complete.

### Open decisions for owner approval
1. Approve **UniFFI-primary + JNI-escape-hatch** bridge (with M2 go/no-go spike).
2. Confirm **minSdk 26** and default ABIs `arm64-v8a` + `x86_64` (optional `armeabi-v7a`).
3. Confirm provisional package/application ID `com.nuru.app` and app name "Nuru".
4. Confirm manual DI (`AppContainer`) for M1 rather than adding Hilt.
5. Approve starting **Milestone 1 only** after this plan is accepted.
