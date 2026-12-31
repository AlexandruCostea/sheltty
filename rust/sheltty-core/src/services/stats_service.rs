use crate::models::stats::{FormattedStats, RawStats, StatLine};
use crate::models::widget::StatKey;
use crate::utils::{bytes, uptime};

pub fn format_stats(raw_stats: &RawStats, keys: &[StatKey]) -> FormattedStats {
    FormattedStats {
        header: raw_stats.model.to_lowercase(),
        lines: keys
            .iter()
            .map(|key| format_stat_line(raw_stats, *key))
            .collect(),
    }
}

fn format_stat_line(raw_stats: &RawStats, key: StatKey) -> StatLine {
    let value = match key {
        StatKey::Os => format!(
            "Android {} (API {})",
            raw_stats.android_release, raw_stats.sdk_int
        ),
        StatKey::Kernel => raw_stats.kernel.clone(),
        StatKey::Uptime => uptime::format_uptime(raw_stats.uptime_ms),
        StatKey::Battery => format_battery(raw_stats),
        StatKey::Memory => {
            format_used_of_total(raw_stats.mem_used_bytes, raw_stats.mem_total_bytes)
        }
        StatKey::Storage => {
            format_used_of_total(raw_stats.storage_used_bytes, raw_stats.storage_total_bytes)
        }
        StatKey::Apps => raw_stats.app_count.to_string(),
        StatKey::Theme => raw_stats.theme_name.clone(),
    };
    StatLine {
        label: key.name_in_config().to_string(),
        value,
    }
}

fn format_battery(raw_stats: &RawStats) -> String {
    let state = if raw_stats.charging { " charging" } else { "" };
    let temp = f64::from(raw_stats.battery_temp_tenths_c) / 10.0;
    format!("{}%{state}, {temp:.1}°C", raw_stats.battery_percent)
}

fn format_used_of_total(used: u64, total: u64) -> String {
    format!(
        "{} / {} GiB",
        bytes::format_as_gib(used),
        bytes::format_as_gib(total)
    )
}
