use crate::api::CoreError;
use crate::models::list::ListItem;
use crate::services::list_service;

#[uniffi::export]
pub fn parse_list_items(source: String) -> Vec<ListItem> {
    list_service::parse_list_items(&source)
}

#[uniffi::export]
pub fn add_list_item(source: String, text: String) -> String {
    list_service::add_list_item(&source, &text)
}

#[uniffi::export]
pub fn toggle_list_item_done(source: String, line: u32) -> Result<String, CoreError> {
    list_service::toggle_list_item_done(&source, line).map_err(CoreError::from)
}

#[uniffi::export]
pub fn swap_list_lines(
    source: String,
    first_line: u32,
    second_line: u32,
) -> Result<String, CoreError> {
    list_service::swap_list_lines(&source, first_line, second_line).map_err(CoreError::from)
}

#[uniffi::export]
pub fn remove_done_list_items(source: String) -> String {
    list_service::remove_done_list_items(&source)
}
