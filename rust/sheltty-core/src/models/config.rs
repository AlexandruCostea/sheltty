use crate::models::widget::WidgetConfig;
use crate::utils::text;

#[derive(Debug, Clone, Default, PartialEq, Eq, uniffi::Record)]
pub struct StatusBarConfig {
    pub keep_system_bar: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ThemeConfig {
    pub name: String,
}

impl Default for ThemeConfig {
    fn default() -> Self {
        Self {
            name: "gruvbox".to_string(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct UnknownKey {
    pub path: String,
    pub line: u32,
}

#[derive(Debug, Clone, Default, PartialEq, Eq, uniffi::Record)]
pub struct Config {
    pub status_bar: StatusBarConfig,
    pub theme: ThemeConfig,
    pub widgets: Vec<WidgetConfig>,
    pub unknown_keys: Vec<UnknownKey>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Enum)]
pub enum ConfigValue {
    Text { v: String },
    Flag { v: bool },
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ConfigIssue {
    pub line: u32,
    pub reason: String,
}

impl ConfigIssue {
    pub fn at_byte_offset(source: &str, offset: usize, reason: String) -> Self {
        Self {
            line: text::line_number_at_byte(source, offset),
            reason,
        }
    }
}
