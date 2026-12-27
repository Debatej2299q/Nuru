package com.nuru.app.nativebridge

/**
 * JNI entry points implemented by `rust-core/crates/bridge`.
 * The library is loaded separately by [NativeLibraryLoader] so loading failures
 * can be handled without initializing this object.
 */
internal object NativeBridge {
    @JvmStatic
    external fun healthCheck(): String
}
