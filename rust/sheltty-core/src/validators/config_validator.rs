use toml::Spanned;
use toml::de::{DeTable, DeValue};

use crate::models::widget::{StatKey, WidgetKind};

fn wrong_type_message(path: &str, what: &str, got: &DeValue) -> String {
    format!("{path}: expected {what}, got {}", got.type_str())
}

pub fn require_string(path: &str, value: &DeValue) -> Result<String, String> {
    value
        .as_str()
        .map(str::to_string)
        .ok_or_else(|| wrong_type_message(path, "a string", value))
}

pub fn require_non_empty_string(path: &str, value: &DeValue) -> Result<String, String> {
    let text = require_string(path, value)?;
    if text.trim().is_empty() {
        return Err(format!("{path}: must not be empty"));
    }
    Ok(text)
}

pub fn require_rows_from_1_to_12(path: &str, value: &DeValue) -> Result<u32, String> {
    let DeValue::Integer(int) = value else {
        return Err(wrong_type_message(path, "an integer", value));
    };
    // A borrowed integer is still text, such as `0x0a`, so it is parsed as TOML again.
    let parsed = format!("n = {int}")
        .parse::<toml::Table>()
        .ok()
        .and_then(|t| t.get("n").and_then(toml::Value::as_integer))
        .and_then(|n| u32::try_from(n).ok())
        .filter(|n| (1..=12).contains(n));
    parsed.ok_or_else(|| format!("{path}: expected an integer from 1 to 12, got {int}"))
}

pub fn require_boolean(path: &str, value: &DeValue) -> Result<bool, String> {
    value
        .as_bool()
        .ok_or_else(|| wrong_type_message(path, "a boolean", value))
}

pub fn require_array<'a, 'i>(
    path: &str,
    value: &'a DeValue<'i>,
) -> Result<&'a [Spanned<DeValue<'i>>], String> {
    value
        .as_array()
        .map(|a| &**a)
        .ok_or_else(|| wrong_type_message(path, "an array", value))
}

pub fn require_table<'a, 'i>(
    path: &str,
    value: &'a DeValue<'i>,
) -> Result<&'a DeTable<'i>, String> {
    value
        .as_table()
        .ok_or_else(|| wrong_type_message(path, "a table", value))
}

fn require_known_name<T: Copy>(
    path: &str,
    value: &DeValue,
    table: &[(&str, T)],
) -> Result<T, String> {
    let name = require_string(path, value)?;
    table
        .iter()
        .find(|(n, _)| *n == name)
        .map(|(_, v)| *v)
        .ok_or_else(|| {
            let all: Vec<&str> = table.iter().map(|(n, _)| *n).collect();
            format!(
                "{path}: unknown value \"{name}\", expected one of {}",
                all.join(", ")
            )
        })
}

pub fn require_known_stat(path: &str, value: &DeValue) -> Result<StatKey, String> {
    let keys = [
        StatKey::Os,
        StatKey::Kernel,
        StatKey::Uptime,
        StatKey::Battery,
        StatKey::Memory,
        StatKey::Storage,
        StatKey::Apps,
        StatKey::Theme,
    ];
    require_known_name(path, value, &keys.map(|k| (k.name_in_config(), k)))
}

pub fn require_known_widget_kind(path: &str, value: &DeValue) -> Result<WidgetKind, String> {
    let kinds = [
        WidgetKind::Stats,
        WidgetKind::List,
        WidgetKind::ScreenTime,
        WidgetKind::Folder,
        WidgetKind::App,
    ];
    require_known_name(path, value, &kinds.map(|k| (k.name_in_config(), k)))
}
