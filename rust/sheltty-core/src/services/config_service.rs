use toml::Spanned;
use toml::de::{DeString, DeTable, DeValue};

use crate::models::config::{Config, ConfigIssue, StatusBarConfig, ThemeConfig, UnknownKey};
use crate::models::widget::{WidgetConfig, WidgetKind};
use crate::utils::text;
use crate::validators::config_validator::{
    require_array, require_boolean, require_known_stat, require_known_widget_kind,
    require_non_empty_string, require_rows_from_1_to_12, require_string, require_table,
};

type Value<'i> = Spanned<DeValue<'i>>;
type Key<'i> = Spanned<DeString<'i>>;
type Validator<'a, T> = fn(&str, &DeValue) -> Result<T, String>;

struct ConfigParser<'a> {
    source: &'a str,
    unknown: Vec<UnknownKey>,
}

impl ConfigParser<'_> {
    fn issue_at_value(&self, v: &Value, reason: String) -> ConfigIssue {
        ConfigIssue::at_byte_offset(self.source, v.span().start, reason)
    }

    fn record_unknown_key(&mut self, path: String, key: &Key) {
        self.unknown.push(UnknownKey {
            path,
            line: text::line_number_at_byte(self.source, key.span().start),
        });
    }

    fn read_value<T>(
        &self,
        path: &str,
        v: &Value,
        validator: Validator<T>,
    ) -> Result<T, ConfigIssue> {
        validator(path, v.get_ref()).map_err(|r| self.issue_at_value(v, r))
    }

    fn read_list<T>(
        &self,
        path: &str,
        v: &Value,
        validator: Validator<T>,
    ) -> Result<Vec<T>, ConfigIssue> {
        let items = require_array(path, v.get_ref()).map_err(|r| self.issue_at_value(v, r))?;
        items
            .iter()
            .map(|item| self.read_value(path, item, validator))
            .collect()
    }

    fn read_status_bar(&mut self, v: &Value) -> Result<StatusBarConfig, ConfigIssue> {
        let table =
            require_table("status_bar", v.get_ref()).map_err(|r| self.issue_at_value(v, r))?;
        let mut status_bar = StatusBarConfig::default();
        for (key, value) in table.iter() {
            let path = format!("status_bar.{}", key.get_ref());
            match key.get_ref().as_ref() {
                "keep_system_bar" => {
                    status_bar.keep_system_bar = self.read_value(&path, value, require_boolean)?
                }
                _ => self.record_unknown_key(path, key),
            }
        }
        Ok(status_bar)
    }

    fn read_theme(&mut self, v: &Value) -> Result<ThemeConfig, ConfigIssue> {
        let table = require_table("theme", v.get_ref()).map_err(|r| self.issue_at_value(v, r))?;
        let mut theme = ThemeConfig::default();
        for (key, value) in table.iter() {
            let path = format!("theme.{}", key.get_ref());
            match key.get_ref().as_ref() {
                "name" => theme.name = self.read_value(&path, value, require_string)?,
                _ => self.record_unknown_key(path, key),
            }
        }
        Ok(theme)
    }

    fn read_widgets(&mut self, v: &Value) -> Result<Vec<WidgetConfig>, ConfigIssue> {
        require_array("widget", v.get_ref())
            .map_err(|r| self.issue_at_value(v, r))?
            .iter()
            .enumerate()
            .map(|(index, item)| self.read_widget(index, item))
            .collect()
    }

    fn read_widget(&mut self, index: usize, item: &Value) -> Result<WidgetConfig, ConfigIssue> {
        let prefix = format!("widget[{index}]");
        let table =
            require_table(&prefix, item.get_ref()).map_err(|r| self.issue_at_value(item, r))?;
        let type_val = table.get("type").ok_or_else(|| {
            self.issue_at_value(item, format!("{prefix}: missing required key \"type\""))
        })?;
        let kind = self.read_value(
            &format!("{prefix}.type"),
            type_val,
            require_known_widget_kind,
        )?;
        let mut widget = WidgetConfig::new(kind);
        for (key, value) in table.iter() {
            let name = key.get_ref().as_ref();
            let path = format!("{prefix}.{name}");
            match name {
                "type" => {}
                "title" => widget.title = Some(self.read_value(&path, value, require_string)?),
                "rows" if kind != WidgetKind::Stats => {
                    widget.rows = self.read_value(&path, value, require_rows_from_1_to_12)?;
                }
                "provider" if kind == WidgetKind::App => {
                    widget.app_widget_provider =
                        Some(self.read_value(&path, value, require_non_empty_string)?);
                }
                "key" if kind.has_key() => {
                    widget.saved_data_key =
                        Some(self.read_value(&path, value, require_non_empty_string)?);
                }
                "items" if kind == WidgetKind::Folder => {
                    widget.folder_app_and_shortcut_ids =
                        self.read_list(&path, value, require_non_empty_string)?;
                }
                "stats" if kind == WidgetKind::Stats => {
                    widget.shown_stats = self.read_list(&path, value, require_known_stat)?;
                }
                _ => self.record_unknown_key(path, key),
            }
        }
        if kind == WidgetKind::App && widget.app_widget_provider.is_none() {
            let reason = format!("{prefix}: app widget requires \"provider\"");
            return Err(self.issue_at_value(item, reason));
        }
        Ok(widget)
    }
}

pub fn parse_config(source: &str) -> Result<Config, ConfigIssue> {
    let root = DeTable::parse(source).map_err(|e| {
        let offset = e.span().map_or(0, |s| s.start);
        ConfigIssue::at_byte_offset(source, offset, e.message().to_string())
    })?;
    let mut parser = ConfigParser {
        source,
        unknown: Vec::new(),
    };
    let mut config = Config::default();
    for (key, value) in root.get_ref().iter() {
        match key.get_ref().as_ref() {
            "status_bar" => config.status_bar = parser.read_status_bar(value)?,
            "theme" => config.theme = parser.read_theme(value)?,
            "widget" => config.widgets = parser.read_widgets(value)?,
            other => parser.record_unknown_key(other.to_string(), key),
        }
    }
    config.unknown_keys = parser.unknown;
    config.unknown_keys.sort_by_key(|u| u.line);
    Ok(config)
}
