use crate::models::stats::{FormattedStats, RawStats};
use crate::models::widget::StatKey;
use crate::services::stats_service;

#[uniffi::export]
pub fn format_stats(raw_stats: RawStats, keys: Vec<StatKey>) -> FormattedStats {
    stats_service::format_stats(&raw_stats, &keys)
}
