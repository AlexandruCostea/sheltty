use crate::utils::uptime::format_uptime;

const MIN: u64 = 60_000;

#[test]
fn drops_leading_zero_units() {
    assert_eq!(format_uptime(0), "0m");
    assert_eq!(format_uptime(59_999), "0m");
    assert_eq!(format_uptime(5 * MIN), "5m");
    assert_eq!(format_uptime(65 * MIN), "1h 5m");
}

#[test]
fn keeps_inner_zero_units() {
    assert_eq!(format_uptime((3 * 1440 + 4 * 60 + 12) * MIN), "3d 4h 12m");
    assert_eq!(format_uptime((2 * 1440 + 5) * MIN), "2d 0h 5m");
}
