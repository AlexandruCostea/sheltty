use crate::utils::bytes::format_as_gib;

#[test]
fn gib_has_one_decimal() {
    assert_eq!(format_as_gib(0), "0.0");
    assert_eq!(format_as_gib(1 << 30), "1.0");
    assert_eq!(format_as_gib(8_160_437_862), "7.6");
}
