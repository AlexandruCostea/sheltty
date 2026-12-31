use crate::models::search::{SearchEntry, SearchResults};
use crate::services::search_service;

#[uniffi::export]
pub fn search_apps_and_commands(
    entries: Vec<SearchEntry>,
    commands: Vec<String>,
    query: String,
    max_entries: u32,
) -> SearchResults {
    search_service::search_apps_and_commands(&entries, &commands, &query, max_entries)
}
