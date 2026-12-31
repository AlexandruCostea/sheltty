use std::collections::HashSet;

use toml_edit::{Array, ArrayOfTables, DocumentMut, Item, Table, Value};

use crate::models::config::{Config, ConfigIssue, ConfigValue};
use crate::models::widget::{DEFAULT_ROWS, WidgetConfig, WidgetKind, default_stats};
use crate::services::config_service;

fn parse_document_and_config(source: &str) -> Result<(DocumentMut, Config), ConfigIssue> {
    let doc = source.parse::<DocumentMut>().map_err(|e| {
        let offset = e.span().map_or(0, |s| s.start);
        ConfigIssue::at_byte_offset(source, offset, e.message().to_string())
    })?;
    let config = config_service::parse_config(source)?;
    Ok((doc, config))
}

fn validate_and_render(doc: DocumentMut) -> Result<String, ConfigIssue> {
    let output = doc.to_string();
    config_service::parse_config(&output)?;
    Ok(output)
}

fn widget_key_name(widget: &WidgetConfig) -> Option<&str> {
    match widget.kind {
        WidgetKind::App => widget.app_widget_provider.as_deref(),
        WidgetKind::List => Some("list"),
        _ => None,
    }
}

fn generate_unused_key(name: &str, existing: &HashSet<String>) -> Option<String> {
    (1..)
        .map(|number| format!("{name}-{number}"))
        .find(|key| !existing.contains(key))
}

fn set_value_keeping_comments(table: &mut Table, key: &str, mut value: Value) {
    if let Some(old) = table.get(key).and_then(Item::as_value) {
        *value.decor_mut() = old.decor().clone();
    }
    table.insert(key, Item::Value(value));
}

fn set_or_remove_value<V: Into<Value>>(table: &mut Table, key: &str, value: Option<V>) {
    match value {
        Some(value) => set_value_keeping_comments(table, key, value.into()),
        None => {
            table.remove(key);
        }
    }
}

fn write_widget_to_table(table: &mut Table, widget: &WidgetConfig) {
    let kind = widget.kind;
    // Defaults are written only over a value that is already there.
    let rows =
        kind != WidgetKind::Stats && (widget.rows != DEFAULT_ROWS || table.contains_key("rows"));
    let stats = kind == WidgetKind::Stats
        && (widget.shown_stats != default_stats() || table.contains_key("stats"));
    let has_folder_ids =
        kind == WidgetKind::Folder && !widget.folder_app_and_shortcut_ids.is_empty();
    let provider = widget.app_widget_provider.as_deref();
    let key = widget.saved_data_key.as_deref();

    set_value_keeping_comments(table, "type", Value::from(kind.name_in_config()));
    set_or_remove_value(table, "title", widget.title.as_deref());
    set_or_remove_value(table, "rows", rows.then(|| i64::from(widget.rows)));
    set_or_remove_value(
        table,
        "provider",
        provider.filter(|_| kind == WidgetKind::App),
    );
    set_or_remove_value(table, "key", key.filter(|_| kind.has_key()));
    set_or_remove_value(
        table,
        "items",
        has_folder_ids.then(|| widget.folder_app_and_shortcut_ids.iter().collect::<Array>()),
    );
    set_or_remove_value(
        table,
        "stats",
        stats.then(|| {
            widget
                .shown_stats
                .iter()
                .map(|k| k.name_in_config())
                .collect::<Array>()
        }),
    );
}

fn take_widget_tables(doc: &mut DocumentMut) -> ArrayOfTables {
    match doc.remove("widget") {
        Some(Item::ArrayOfTables(t)) => t,
        Some(Item::Value(Value::Array(arr))) => {
            let mut t = ArrayOfTables::new();
            for inline in arr.iter().filter_map(Value::as_inline_table) {
                t.push(inline.clone().into_table());
            }
            t
        }
        _ => ArrayOfTables::new(),
    }
}

fn put_widget_tables(doc: &mut DocumentMut, tables: ArrayOfTables) {
    if !tables.is_empty() {
        doc.insert("widget", Item::ArrayOfTables(tables));
    }
}

fn widget_index_out_of_range(index: u32, len: usize) -> ConfigIssue {
    ConfigIssue {
        line: 1,
        reason: format!("widget index {index} out of range (len {len})"),
    }
}

fn collect_widget_keys(widgets: &[WidgetConfig]) -> HashSet<String> {
    widgets
        .iter()
        .filter_map(|w| w.saved_data_key.clone())
        .collect()
}

fn generate_key_if_missing(widget: &WidgetConfig, existing: &HashSet<String>) -> Option<String> {
    if widget.saved_data_key.is_some() {
        return None;
    }
    generate_unused_key(widget_key_name(widget)?, existing)
}

fn with_key_if_missing(widget: &WidgetConfig, existing: &[WidgetConfig]) -> WidgetConfig {
    let mut widget = widget.clone();
    if let Some(key) = generate_key_if_missing(&widget, &collect_widget_keys(existing)) {
        widget.saved_data_key = Some(key);
    }
    widget
}

pub fn add_widget(source: &str, widget: &WidgetConfig) -> Result<String, ConfigIssue> {
    let (mut doc, existing) = parse_document_and_config(source)?;
    let mut table = Table::new();
    write_widget_to_table(&mut table, &with_key_if_missing(widget, &existing.widgets));
    let mut tables = take_widget_tables(&mut doc);
    tables.push(table);
    put_widget_tables(&mut doc, tables);
    validate_and_render(doc)
}

pub fn add_missing_widget_keys(source: &str) -> Result<String, ConfigIssue> {
    let (mut doc, config) = parse_document_and_config(source)?;
    let mut keys = collect_widget_keys(&config.widgets);
    let mut tables = take_widget_tables(&mut doc);
    let mut changed = false;
    for (table, widget) in tables.iter_mut().zip(&config.widgets) {
        if let Some(key) = generate_key_if_missing(widget, &keys) {
            set_value_keeping_comments(table, "key", Value::from(key.as_str()));
            keys.insert(key);
            changed = true;
        }
    }
    if !changed {
        return Ok(source.to_string());
    }
    put_widget_tables(&mut doc, tables);
    validate_and_render(doc)
}

pub fn remove_widget(source: &str, index: u32) -> Result<String, ConfigIssue> {
    let (mut doc, _) = parse_document_and_config(source)?;
    let idx = index as usize;
    let mut tables = take_widget_tables(&mut doc);
    if idx >= tables.len() {
        return Err(widget_index_out_of_range(index, tables.len()));
    }
    tables.remove(idx);
    put_widget_tables(&mut doc, tables);
    validate_and_render(doc)
}

pub fn move_widget(source: &str, from: u32, to: u32) -> Result<String, ConfigIssue> {
    let (mut doc, _) = parse_document_and_config(source)?;
    let from_idx = from as usize;
    let to_idx = to as usize;
    let mut tables = take_widget_tables(&mut doc);
    let len = tables.len();
    if from_idx >= len {
        return Err(widget_index_out_of_range(from, len));
    }
    if to_idx >= len {
        return Err(widget_index_out_of_range(to, len));
    }
    if from_idx != to_idx {
        let mut items = Vec::with_capacity(len);
        while !tables.is_empty() {
            items.push(tables.remove(0));
        }
        let positions: Vec<Option<isize>> = items.iter().map(Table::position).collect();
        let moved = items.remove(from_idx);
        items.insert(to_idx, moved);
        for (mut item, pos) in items.into_iter().zip(positions) {
            item.set_position(pos);
            tables.push(item);
        }
    }
    put_widget_tables(&mut doc, tables);
    validate_and_render(doc)
}

pub fn update_widget(
    source: &str,
    index: u32,
    widget: &WidgetConfig,
) -> Result<String, ConfigIssue> {
    let (mut doc, existing) = parse_document_and_config(source)?;
    let idx = index as usize;
    let mut tables = take_widget_tables(&mut doc);
    let len = tables.len();
    let Some(table) = tables.get_mut(idx) else {
        return Err(widget_index_out_of_range(index, len));
    };
    write_widget_to_table(table, &with_key_if_missing(widget, &existing.widgets));
    put_widget_tables(&mut doc, tables);
    validate_and_render(doc)
}

pub fn set_config_value(
    source: &str,
    path: &str,
    value: &ConfigValue,
) -> Result<String, ConfigIssue> {
    let (mut doc, _) = parse_document_and_config(source)?;
    let (section, key) = path
        .split_once('.')
        .filter(|(section, key)| !section.is_empty() && !key.is_empty() && !key.contains('.'))
        .ok_or_else(|| ConfigIssue {
            line: 1,
            reason: format!("invalid config path \"{path}\""),
        })?;
    let val = match value {
        ConfigValue::Text { v } => Value::from(v.as_str()),
        ConfigValue::Flag { v } => Value::from(*v),
    };
    match doc.entry(section).or_insert(Item::Table(Table::new())) {
        Item::Table(table) => set_value_keeping_comments(table, key, val),
        Item::Value(Value::InlineTable(inline)) => {
            inline.insert(key, val);
        }
        other => {
            let mut table = Table::new();
            set_value_keeping_comments(&mut table, key, val);
            *other = Item::Table(table);
        }
    }
    validate_and_render(doc)
}
