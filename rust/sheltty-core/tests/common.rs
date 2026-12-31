use crate::models::stats::RawStats;
use crate::models::theme::Theme;
use crate::services::theme_service;

pub const GRUVBOX: &str = include_str!("../../../themes/gruvbox.toml");

pub fn minimal(extra: &str) -> String {
    format!(
        "name = \"t\"\n[colors]\nbackground = \"#282828\"\nsurface = \"#1d2021\"\n\
         foreground = \"#d4be98\"\nmuted = \"#a89984\"\ndim = \"#5a524c\"\n\
         border = \"#45403d\"\naccent = \"#d8a657\"\naccent2 = \"#89b482\"\n\
         selection = \"#3c3836\"\ngood = \"#a9b665\"\nwarning = \"#e78a4e\"\n\
         critical = \"#ea6962\"\n[style]\nborder_dp = 1\ncorner_dp = 0\ngap_dp = 8\n\
         font_size = 14\nshell = \"whelk\"\n{extra}"
    )
}

pub fn parsed(source: &str) -> Theme {
    theme_service::parse_theme(source).unwrap()
}

pub const MOODS: [&str; 6] = ["asleep", "hiding", "hot", "tired", "eating", "idle"];

pub fn crab_layer(name: &str) -> String {
    let path = format!(
        "{}/../../sprites/crab/{name}.txt",
        env!("CARGO_MANIFEST_DIR")
    );
    std::fs::read_to_string(&path).unwrap_or_else(|e| panic!("{path}: {e}"))
}

pub fn input() -> RawStats {
    RawStats {
        model: "Pixel 9".to_string(),
        android_release: "16".to_string(),
        sdk_int: 36,
        kernel: "6.1.99".to_string(),
        uptime_ms: (3 * 1440 + 4 * 60 + 12) * 60_000,
        battery_percent: 84,
        charging: true,
        battery_temp_tenths_c: 312,
        mem_used_bytes: 3_328_599_654,
        mem_total_bytes: 8_160_437_862,
        storage_used_bytes: 3_328_599_654,
        storage_total_bytes: 8_160_437_862,
        app_count: 142,
        theme_name: "gruvbox".to_string(),
    }
}
