use crate::api::CoreError;
use crate::models::theme::Theme;
use crate::services::theme_service;

#[uniffi::export]
pub fn parse_theme(source: String) -> Result<Theme, CoreError> {
    theme_service::parse_theme(&source).map_err(|reason| CoreError::InvalidTheme { reason })
}
