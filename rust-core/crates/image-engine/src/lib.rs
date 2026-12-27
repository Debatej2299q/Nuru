//! Nuru image-engine crate. Implementation begins in its corresponding milestone.

pub fn module_name() -> &'static str {
    "image-engine"
}

pub fn core_version() -> &'static str {
    nuru_common::CORE_VERSION
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn reports_module_name_and_links_common() {
        assert_eq!(module_name(), "image-engine");
        assert!(!core_version().is_empty());
    }
}
