use crate::api::CoreError;
use crate::models::config::{Config, ConfigValue};
use crate::models::config_highlight::HighlightedConfigLine;
use crate::models::widget::{WidgetConfig, WidgetKind};
use crate::services::{config_edit_service, config_highlight_service, config_service};

#[uniffi::export]
pub fn parse_config(source: String) -> Result<Config, CoreError> {
    config_service::parse_config(&source).map_err(CoreError::from)
}

#[uniffi::export]
pub fn add_widget(
    source: String,
    kind: WidgetKind,
    provider: Option<String>,
) -> Result<String, CoreError> {
    let widget = WidgetConfig {
        app_widget_provider: provider,
        ..WidgetConfig::new(kind)
    };
    config_edit_service::add_widget(&source, &widget).map_err(CoreError::from)
}

#[uniffi::export]
pub fn add_missing_widget_keys(source: String) -> Result<String, CoreError> {
    config_edit_service::add_missing_widget_keys(&source).map_err(CoreError::from)
}

#[uniffi::export]
pub fn remove_widget(source: String, index: u32) -> Result<String, CoreError> {
    config_edit_service::remove_widget(&source, index).map_err(CoreError::from)
}

#[uniffi::export]
pub fn move_widget(source: String, from: u32, to: u32) -> Result<String, CoreError> {
    config_edit_service::move_widget(&source, from, to).map_err(CoreError::from)
}

#[uniffi::export]
pub fn update_widget(
    source: String,
    index: u32,
    widget: WidgetConfig,
) -> Result<String, CoreError> {
    config_edit_service::update_widget(&source, index, &widget).map_err(CoreError::from)
}

#[uniffi::export]
pub fn set_config_value(
    source: String,
    path: String,
    value: ConfigValue,
) -> Result<String, CoreError> {
    config_edit_service::set_config_value(&source, &path, &value).map_err(CoreError::from)
}

#[uniffi::export]
pub fn highlight_config(source: String) -> Vec<HighlightedConfigLine> {
    config_highlight_service::highlight_config(&source)
}
