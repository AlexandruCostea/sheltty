#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct RawStats {
    pub model: String,
    pub android_release: String,
    pub sdk_int: u32,
    pub kernel: String,
    pub uptime_ms: u64,
    pub battery_percent: u8,
    pub charging: bool,
    pub battery_temp_tenths_c: i32,
    pub mem_used_bytes: u64,
    pub mem_total_bytes: u64,
    pub storage_used_bytes: u64,
    pub storage_total_bytes: u64,
    pub app_count: u32,
    pub theme_name: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct StatLine {
    pub label: String,
    pub value: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FormattedStats {
    pub header: String,
    pub lines: Vec<StatLine>,
}
