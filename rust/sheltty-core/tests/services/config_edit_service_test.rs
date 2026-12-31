use crate::models::config::ConfigValue;
use crate::models::widget::{StatKey, WidgetConfig, WidgetKind};
use crate::services::config_edit_service::{
    add_missing_widget_keys, add_widget, move_widget, remove_widget, set_config_value,
    update_widget,
};
use crate::services::config_service::parse_config;

const BUNDLED: &str = include_str!("../../../../config/sheltty.toml");

#[test]
fn round_trips_bundled_file_preserving_comments_and_order() {
    let edited = set_config_value(
        BUNDLED,
        "theme.name",
        &ConfigValue::Text {
            v: "everforest".to_string(),
        },
    )
    .unwrap();
    assert!(edited.contains("# sheltty.toml: the whole home screen is set here."));
    assert!(edited.contains("# The palette."));
    assert!(edited.contains("name = \"everforest\""));
    let parsed = parse_config(&edited).unwrap();
    assert_eq!(parsed.theme.name, "everforest");

    let with_list = add_widget(&edited, &WidgetConfig::new(WidgetKind::List)).unwrap();
    assert!(with_list.contains("# The palette."));
    assert_eq!(parse_config(&with_list).unwrap().widgets.len(), 2);

    let back = remove_widget(&with_list, 1).unwrap();
    assert_eq!(parse_config(&back).unwrap().widgets.len(), 1);
    let empty = remove_widget(&back, 0).unwrap();
    assert!(parse_config(&empty).unwrap().widgets.is_empty());
    assert!(empty.contains("# Keep Android's own status bar on screen."));
}

#[test]
fn preserves_comments_key_order_and_unknown_keys_across_edits() {
    let src = r#"# top comment
[status_bar]
# keep bar before future_flag
keep_system_bar = false # inline bar comment
future_flag = "yes"

# first widget comment
[[widget]]
extra = 42
type = "list"
rows = 4 # keep rows comment

# second widget comment
[[widget]]
type = "screen-time"
rows = 4
unknown_st = "keep"
"#;

    let s1 = set_config_value(
        src,
        "status_bar.keep_system_bar",
        &ConfigValue::Flag { v: true },
    )
    .unwrap();
    assert!(s1.contains("# inline bar comment"));
    assert!(s1.contains("future_flag = \"yes\""));
    assert!(s1.find("keep_system_bar = true").unwrap() < s1.find("future_flag =").unwrap());

    let mut updated_list = WidgetConfig::new(WidgetKind::List);
    updated_list.title = Some("tasks".to_string());
    updated_list.rows = 6;
    let s2 = update_widget(&s1, 0, &updated_list).unwrap();
    assert!(s2.contains("extra = 42"));
    assert!(s2.contains("rows = 6 # keep rows comment"));
    let c2 = parse_config(&s2).unwrap();
    assert_eq!(c2.widgets[0].title.as_deref(), Some("tasks"));
    assert_eq!(c2.widgets[0].rows, 6);
    assert_eq!(c2.unknown_keys.len(), 3);

    let s3 = move_widget(&s2, 1, 0).unwrap();
    assert!(s3.contains("extra = 42"));
    assert!(s3.contains("unknown_st = \"keep\""));
    assert!(s3.contains("# first widget comment"));
    assert!(s3.contains("# second widget comment"));
    let c3 = parse_config(&s3).unwrap();
    assert_eq!(c3.widgets[0].kind, WidgetKind::ScreenTime);
    assert_eq!(c3.widgets[0].rows, 4);
    assert_eq!(c3.widgets[1].kind, WidgetKind::List);
    assert_eq!(c3.widgets[1].rows, 6);

    let s4 = move_widget(&s3, 0, 0).unwrap();
    assert_eq!(parse_config(&s4).unwrap().widgets.len(), 2);
}

#[test]
fn app_widget_key_is_its_provider_and_the_first_free_number() {
    let mut app = WidgetConfig::new(WidgetKind::App);
    app.app_widget_provider = Some("me.proton.android.calendar".to_string());

    let first_a = add_widget("", &app).unwrap();
    let first_b = add_widget("", &app).unwrap();
    assert_eq!(first_a, first_b);

    let key1 = parse_config(&first_a).unwrap().widgets[0]
        .saved_data_key
        .clone()
        .unwrap();
    assert_eq!(key1, "me.proton.android.calendar-1");

    let second = add_widget(&first_a, &app).unwrap();
    let parsed = parse_config(&second).unwrap();
    let key2 = parsed.widgets[1].saved_data_key.clone().unwrap();
    assert_eq!(key2, "me.proton.android.calendar-2");

    let mut explicit = app.clone();
    explicit.saved_data_key = Some("custom".to_string());
    let third = add_widget(&second, &explicit).unwrap();
    let parsed3 = parse_config(&third).unwrap();
    assert_eq!(parsed3.widgets[2].saved_data_key.as_deref(), Some("custom"));
}

#[test]
fn update_widget_handles_every_kind_and_optional_field() {
    let mut app = WidgetConfig::new(WidgetKind::App);
    app.title = Some("cal".to_string());
    app.app_widget_provider = Some("com.example.cal".to_string());
    let s = add_widget("", &app).unwrap();

    let mut st = WidgetConfig::new(WidgetKind::ScreenTime);
    st.rows = 5;
    let s = update_widget(&s, 0, &st).unwrap();
    let p = parse_config(&s).unwrap();
    assert_eq!(p.widgets[0].kind, WidgetKind::ScreenTime);
    assert_eq!(p.widgets[0].rows, 5);
    assert_eq!(p.widgets[0].title, None);
    assert!(p.unknown_keys.is_empty());

    let mut back_app = WidgetConfig::new(WidgetKind::App);
    back_app.app_widget_provider = Some("com.example.cal".to_string());
    let s = update_widget(&s, 0, &back_app).unwrap();
    let p = parse_config(&s).unwrap();
    assert_eq!(p.widgets[0].kind, WidgetKind::App);
    assert!(p.widgets[0].saved_data_key.is_some());

    let mut folder = WidgetConfig::new(WidgetKind::Folder);
    folder.title = Some("comms".to_string());
    folder.rows = 5;
    folder.folder_app_and_shortcut_ids = vec![
        "com.mail/A#0".to_string(),
        "com.instagram.android/camera#0".to_string(),
        "com.termux.widget/claude#0".to_string(),
    ];
    let s = add_widget("", &folder).unwrap();
    assert!(s.contains("type = \"folder\""));
    let parsed_folder = parse_config(&s).unwrap();
    assert_eq!(parsed_folder.widgets[0].rows, 5);
    assert_eq!(
        parsed_folder.widgets[0].folder_app_and_shortcut_ids,
        folder.folder_app_and_shortcut_ids
    );
    let cleared = update_widget(&s, 0, &WidgetConfig::new(WidgetKind::Folder)).unwrap();
    assert!(
        parse_config(&cleared).unwrap().widgets[0]
            .folder_app_and_shortcut_ids
            .is_empty()
    );

    let mut custom_stats = WidgetConfig::new(WidgetKind::Stats);
    custom_stats.shown_stats = vec![
        StatKey::Os,
        StatKey::Kernel,
        StatKey::Uptime,
        StatKey::Battery,
        StatKey::Memory,
        StatKey::Storage,
        StatKey::Apps,
        StatKey::Theme,
    ];
    let s = add_widget("", &custom_stats).unwrap();
    assert_eq!(
        parse_config(&s).unwrap().widgets[0].shown_stats,
        custom_stats.shown_stats
    );
    let mut empty_stats = WidgetConfig::new(WidgetKind::Stats);
    empty_stats.shown_stats = Vec::new();
    let s = update_widget(&s, 0, &empty_stats).unwrap();
    assert!(parse_config(&s).unwrap().widgets[0].shown_stats.is_empty());
    let switched = update_widget(&s, 0, &WidgetConfig::new(WidgetKind::List)).unwrap();
    assert!(!switched.contains("stats ="));

    for kind in [
        WidgetKind::Stats,
        WidgetKind::List,
        WidgetKind::ScreenTime,
        WidgetKind::Folder,
    ] {
        let added = add_widget("", &WidgetConfig::new(kind)).unwrap();
        assert_eq!(parse_config(&added).unwrap().widgets[0].kind, kind);
    }
}

#[test]
fn handles_inline_tables_and_inline_widget_arrays() {
    let src =
        "status_bar = { keep_system_bar = false }\nwidget = [{ type = \"list\", rows = 2 }]\n";
    let s1 = set_config_value(
        src,
        "status_bar.keep_system_bar",
        &ConfigValue::Flag { v: true },
    )
    .unwrap();
    let p1 = parse_config(&s1).unwrap();
    assert!(p1.status_bar.keep_system_bar);

    let s2 = add_widget(&s1, &WidgetConfig::new(WidgetKind::List)).unwrap();
    let p2 = parse_config(&s2).unwrap();
    assert_eq!(p2.widgets.len(), 2);
    assert_eq!(p2.widgets[0].rows, 2);
    assert_eq!(p2.widgets[1].kind, WidgetKind::List);
}

#[test]
fn set_config_value_creates_or_replaces_the_section() {
    let s = set_config_value(
        "",
        "theme.name",
        &ConfigValue::Text {
            v: "everforest".to_string(),
        },
    )
    .unwrap();
    assert_eq!(parse_config(&s).unwrap().theme.name, "everforest");

    let s = set_config_value("extra = 1\n", "extra.flag", &ConfigValue::Flag { v: true }).unwrap();
    assert_eq!(parse_config(&s).unwrap().unknown_keys[0].path, "extra");
}

#[test]
fn invalid_inputs_and_out_of_range_edits_return_config_issues() {
    assert!(add_widget("[home\n", &WidgetConfig::new(WidgetKind::List)).is_err());

    assert!(remove_widget("[status_bar]\nkeep_system_bar = 1\n", 0).is_err());

    assert!(remove_widget("", 0).is_err());
    let one = add_widget("", &WidgetConfig::new(WidgetKind::List)).unwrap();
    assert!(remove_widget(&one, 1).is_err());
    assert!(move_widget(&one, 1, 0).is_err());
    assert!(move_widget(&one, 0, 1).is_err());
    assert!(update_widget(&one, 1, &WidgetConfig::new(WidgetKind::List)).is_err());

    let bad_app = WidgetConfig::new(WidgetKind::App);
    assert!(add_widget("", &bad_app).is_err());
    assert!(update_widget(&one, 0, &bad_app).is_err());
    let mut bad_rows = WidgetConfig::new(WidgetKind::List);
    bad_rows.rows = 99;
    assert!(add_widget("", &bad_rows).is_err());

    assert!(
        set_config_value("", "nodot", &ConfigValue::Flag { v: true })
            .unwrap_err()
            .reason
            .contains("invalid config path")
    );
    assert!(set_config_value("", ".key", &ConfigValue::Flag { v: true }).is_err());
    assert!(set_config_value("", "a.", &ConfigValue::Flag { v: true }).is_err());
    assert!(set_config_value("", "a.b.c", &ConfigValue::Flag { v: true }).is_err());
    assert!(set_config_value("", "theme.name", &ConfigValue::Flag { v: true }).is_err());
    let text = ConfigValue::Text {
        v: "yes".to_string(),
    };
    assert!(set_config_value("", "status_bar.keep_system_bar", &text).is_err());
}

#[test]
fn add_missing_widget_keys_fills_missing_app_and_list_keys_and_keeps_formatting() {
    let src = "# mine\n[[widget]]\ntype = \"stats\"\n\n[[widget]]\ntype = \"list\"\n\n[[widget]]\ntype = \"list\"\n\n[[widget]]\ntype = \"app\" # cal\nprovider = \"com.a\"\n\n[[widget]]\ntype = \"app\"\nprovider = \"com.a\"\n\n[[widget]]\ntype = \"app\"\nprovider = \"com.b\"\nkey = \"keep01\"\n";
    let out = add_missing_widget_keys(src).unwrap();
    assert!(out.starts_with("# mine\n"));
    assert!(out.contains("type = \"app\" # cal"));
    let widgets = parse_config(&out).unwrap().widgets;
    assert!(widgets[0].saved_data_key.is_none());
    let l1 = widgets[1].saved_data_key.clone().unwrap();
    let l2 = widgets[2].saved_data_key.clone().unwrap();
    let k1 = widgets[3].saved_data_key.clone().unwrap();
    let k2 = widgets[4].saved_data_key.clone().unwrap();
    assert_eq!([l1, l2], ["list-1", "list-2"]);
    assert_eq!([k1, k2], ["com.a-1", "com.a-2"]);
    assert_eq!(widgets[5].saved_data_key.as_deref(), Some("keep01"));
    assert_eq!(add_missing_widget_keys(&out).unwrap(), out);
}

#[test]
fn add_missing_widget_keys_returns_source_unchanged_without_keyed_widgets() {
    assert_eq!(add_missing_widget_keys("").unwrap(), "");
    let src = "[[widget]]\ntype = \"stats\"\n";
    assert_eq!(add_missing_widget_keys(src).unwrap(), src);
    assert!(add_missing_widget_keys("[status_bar\n").is_err());
}
