use crate::models::widget::StatKey;
use crate::services::stats_service::format_stats;

use crate::tests::common::input;

fn pairs(keys: &[StatKey]) -> Vec<(String, String)> {
    format_stats(&input(), keys)
        .lines
        .into_iter()
        .map(|l| (l.label, l.value))
        .collect()
}

#[test]
fn header_is_model_lowercase() {
    assert_eq!(format_stats(&input(), &[]).header, "pixel 9");
}

#[test]
fn every_key_gives_its_line_in_order() {
    let all = [
        StatKey::Os,
        StatKey::Kernel,
        StatKey::Uptime,
        StatKey::Battery,
        StatKey::Memory,
        StatKey::Storage,
        StatKey::Apps,
        StatKey::Theme,
    ];
    let want = [
        ("os", "Android 16 (API 36)"),
        ("kernel", "6.1.99"),
        ("uptime", "3d 4h 12m"),
        ("battery", "84% charging, 31.2°C"),
        ("memory", "3.1 / 7.6 GiB"),
        ("storage", "3.1 / 7.6 GiB"),
        ("apps", "142"),
        ("theme", "gruvbox"),
    ];
    let want: Vec<(String, String)> = want
        .iter()
        .map(|(k, v)| (k.to_string(), v.to_string()))
        .collect();
    assert_eq!(pairs(&all), want);
}

#[test]
fn only_the_asked_keys_are_listed() {
    assert_eq!(pairs(&[StatKey::Theme]).len(), 1);
}

#[test]
fn battery_without_charging_has_no_word() {
    let mut i = input();
    i.charging = false;
    i.battery_temp_tenths_c = -25;
    assert_eq!(
        format_stats(&i, &[StatKey::Battery]).lines[0].value,
        "84%, -2.5°C"
    );
}

#[test]
fn negative_battery_temperature_keeps_its_sign() {
    let mut i = input();
    i.battery_temp_tenths_c = -5;
    assert!(
        format_stats(&i, &[StatKey::Battery]).lines[0]
            .value
            .ends_with(", -0.5°C")
    );
}

#[test]
fn zero_totals_format_as_zero_gib() {
    let mut i = input();
    i.mem_used_bytes = 0;
    i.mem_total_bytes = 0;
    i.storage_used_bytes = 0;
    i.storage_total_bytes = 0;
    let lines = format_stats(&i, &[StatKey::Memory, StatKey::Storage]).lines;
    assert_eq!(lines[0].value, "0.0 / 0.0 GiB");
    assert_eq!(lines[1].value, "0.0 / 0.0 GiB");
}
