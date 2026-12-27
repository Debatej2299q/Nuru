//! Shared types, error codes, limits, and configuration for the Nuru native core.

pub const CORE_VERSION: &str = env!("CARGO_PKG_VERSION");

pub fn module_name() -> &'static str {
    "common"
}

/// Stable error codes surfaced across the native boundary.
#[derive(Debug, Clone, Copy, PartialEq, Eq, thiserror::Error)]
pub enum NativeErrorCode {
    #[error("invalid argument")]
    InvalidArgument,
    #[error("not found")]
    NotFound,
    #[error("i/o error")]
    Io,
    #[error("permission denied")]
    PermissionDenied,
    #[error("corrupt archive")]
    CorruptArchive,
    #[error("unsupported format")]
    UnsupportedFormat,
    #[error("limit exceeded")]
    LimitExceeded,
    #[error("cancelled")]
    Cancelled,
    #[error("network error")]
    Network,
    #[error("http error")]
    Http,
    #[error("timeout")]
    Timeout,
    #[error("checksum mismatch")]
    ChecksumMismatch,
    #[error("busy")]
    Busy,
    #[error("internal error")]
    Internal,
    #[error("panic")]
    Panic,
}

/// Structured native error. `code` is stable; `message` is for diagnostics.
#[derive(Debug, Clone, PartialEq, Eq, thiserror::Error)]
#[error("{code}: {message}")]
pub struct NuruError {
    pub code: NativeErrorCode,
    pub message: String,
    pub retryable: bool,
}

impl NuruError {
    pub fn new(code: NativeErrorCode, message: impl Into<String>) -> Self {
        Self {
            code,
            message: message.into(),
            retryable: false,
        }
    }

    pub fn retryable(mut self, retryable: bool) -> Self {
        self.retryable = retryable;
        self
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exposes_core_version_and_name() {
        assert!(!CORE_VERSION.is_empty());
        assert_eq!(module_name(), "common");
    }

    #[test]
    fn error_formats_with_code() {
        let error = NuruError::new(NativeErrorCode::Io, "disk full").retryable(true);
        assert!(error.to_string().contains("i/o error"));
        assert!(error.retryable);
    }
}
