# ADR 0001 — Milestone 1 build integration and temporary bridge

## Status
Accepted for Milestone 1.

## Decisions

1. **Direct Cargo + NDK linker invocation from Gradle.** Rather than requiring
   the `cargo-ndk` binary, Gradle runs `cargo build --target <triple>` with
   `CARGO_TARGET_<TRIPLE>_LINKER`, `CC_<target>`, `CXX_<target>`, `AR_<target>`
   and `ANDROID_NDK_HOME` pointing at NDK 27.2.12479018. This keeps CI and local
   builds reproducible with only Cargo and the Android NDK installed. Each
   target builds `libnuru_core.so`, which is copied into
   `app/build/generated/rustJniLibs/<variant>/<abi>/`.
2. **ABI defaults.** Debug and release builds target `arm64-v8a` and `x86_64` by
   default. Override with `-Pnuru.abis=...` for `armeabi-v7a` or a release-only
   `arm64-v8a` build. The 16 KB max-page-size linker flag is applied.
3. **Temporary JNI health check.** Milestone 1 exposes one JNI method,
   `NativeBridge.healthCheck()`, returning `ok|<version>|<modules>`. It exists
   only to verify library loading, symbol naming, linking of all engine crates,
   and Kotlin error handling. Milestone 2 evaluates UniFFI vs JNI and replaces
   this with the stable facade behind `NativeGateway`.
4. **Package id.** Provisional application id and namespace: `com.nuru.app`.
5. **Manual DI.** `DefaultAppContainer` wires Room, DataStore, repositories, and
   the native gateway without adding Hilt in Milestone 1.
6. **Toolchain pins.** JDK 17, Gradle 8.9 wrapper, AGP 8.7.3, Kotlin 2.0.21,
   KSP 2.0.21-1.0.28, NDK 27.2.12479018, Rust 1.100.0, compile/target SDK 35,
   minSdk 26.
