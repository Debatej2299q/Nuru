#[test]
fn bridge_reports_healthy_core() {
    let report = nuru_core::health_line();
    let parts: Vec<&str> = report.split('|').collect();
    assert_eq!(parts.len(), 3);
    assert_eq!(parts[0], "ok");
    assert_eq!(parts[1], env!("CARGO_PKG_VERSION"));
}

#[test]
fn bridge_lists_expected_modules() {
    let modules = nuru_core::health_modules();
    assert_eq!(modules.len(), 9);
    assert!(modules.contains(&"image-engine"));
    assert!(modules.contains(&"archive-engine"));
    assert!(modules.contains(&"file-engine"));
    assert!(modules.contains(&"bridge"));
}
