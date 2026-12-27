//! Native bridge facade.
//!
//! Milestone 1 exposes only a health check to verify that the shared library
//! builds, links every engine crate, and can be loaded from Kotlin. Milestone 2
//! replaces the temporary JNI entry point with the evaluated UniFFI/JNI facade.

use nuru_common::CORE_VERSION;

pub fn module_name() -> &'static str {
    "bridge"
}

pub fn health_modules() -> Vec<&'static str> {
    vec![
        nuru_common::module_name(),
        nuru_image_engine::module_name(),
        nuru_archive_engine::module_name(),
        nuru_cache_engine::module_name(),
        nuru_download_engine::module_name(),
        nuru_processing_engine::module_name(),
        nuru_search_engine::module_name(),
        nuru_file_engine::module_name(),
        module_name(),
    ]
}

/// Single-line health report: `ok|<version>|<comma-separated modules>`.
pub fn health_line() -> String {
    format!("ok|{CORE_VERSION}|{}", health_modules().join(","))
}

#[cfg(target_os = "android")]
mod android_jni {
    use jni::objects::JClass;
    use jni::sys::jstring;
    use jni::JNIEnv;

    #[no_mangle]
    #[allow(non_snake_case)]
    pub extern "system" fn Java_com_nuru_app_nativebridge_NativeBridge_healthCheck<'local>(
        env: JNIEnv<'local>,
        _class: JClass<'local>,
    ) -> jstring {
        let report = std::panic::catch_unwind(super::health_line)
            .unwrap_or_else(|_| "error|internal panic".to_string());
        match env.new_string(report) {
            Ok(value) => value.into_raw(),
            Err(_) => std::ptr::null_mut(),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn health_line_contains_version_and_all_modules() {
        let line = health_line();
        assert!(line.starts_with("ok|0.1.0|"), "unexpected line: {line}");
        for module in [
            "common",
            "image-engine",
            "archive-engine",
            "cache-engine",
            "download-engine",
            "processing-engine",
            "search-engine",
            "file-engine",
            "bridge",
        ] {
            assert!(line.contains(module), "missing module {module} in {line}");
        }
    }
}
