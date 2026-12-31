use crate::api::{
    CoreError, add_missing_widget_keys, add_widget, highlight_config, move_widget, parse_config,
    remove_widget, set_config_value, update_widget,
};
use crate::models::config::{Config, ConfigValue};
use crate::models::widget::{WidgetConfig, WidgetKind};

#[test]
fn parse_config_returns_the_config() {
    assert_eq!(parse_config(String::new()).unwrap(), Config::default());
    let parsed = parse_config("[[widget]]\ntype = \"list\"\n".to_string()).unwrap();
    assert_eq!(parsed.widgets.len(), 1);
    assert_eq!(parsed.widgets[0].kind, WidgetKind::List);
}

#[test]
fn parse_config_maps_the_issue_into_invalid_config() {
    let err = parse_config("[status_bar]\nkeep_system_bar = 1\n".to_string()).unwrap_err();
    let CoreError::InvalidConfig { line, reason } = &err else {
        panic!("wrong variant: {err:?}");
    };
    assert_eq!(*line, 2);
    assert_eq!(
        reason,
        "status_bar.keep_system_bar: expected a boolean, got integer"
    );
    assert_eq!(
        err.to_string(),
        "invalid config at line 2: status_bar.keep_system_bar: expected a boolean, got integer"
    );
}

#[test]
fn config_edit_exports_delegate() {
    let s = add_widget(String::new(), WidgetKind::List, None).unwrap();
    let s = add_widget(s, WidgetKind::App, Some("com.a".to_string())).unwrap();
    let app = parse_config(s.clone()).unwrap().widgets[1].clone();
    assert_eq!(app.app_widget_provider.as_deref(), Some("com.a"));
    let s = move_widget(s, 1, 0).unwrap();
    let s = update_widget(s, 0, WidgetConfig { rows: 5, ..app }).unwrap();
    let s = set_config_value(
        s,
        "theme.name".to_string(),
        ConfigValue::Text {
            v: "everforest".to_string(),
        },
    )
    .unwrap();
    let parsed = parse_config(s.clone()).unwrap();
    assert_eq!(parsed.theme.name, "everforest");
    assert_eq!(parsed.widgets[0].rows, 5);
    let s = remove_widget(s, 0).unwrap();
    assert_eq!(parse_config(s).unwrap().widgets.len(), 1);
}

#[test]
fn highlight_config_delegates() {
    let lines = highlight_config("[status_bar]\nblur = 1\n".to_string());
    assert_eq!(lines.len(), 2);
    assert!(lines[1].unknown);
}

#[test]
fn add_missing_widget_keys_delegates_and_maps_errors() {
    let out =
        add_missing_widget_keys("[[widget]]\ntype = \"app\"\nprovider = \"com.a\"\n".to_string())
            .unwrap();
    assert!(
        parse_config(out).unwrap().widgets[0]
            .saved_data_key
            .is_some()
    );
    assert!(matches!(
        add_missing_widget_keys("[home\n".to_string()),
        Err(CoreError::InvalidConfig { .. })
    ));
}
