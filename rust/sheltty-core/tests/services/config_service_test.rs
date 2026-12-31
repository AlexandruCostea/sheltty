use crate::models::config::{Config, ConfigIssue, UnknownKey};
use crate::models::widget::{StatKey, WidgetConfig, WidgetKind};
use crate::services::config_service::parse_config;

const BUNDLED: &str = include_str!("../../../../config/sheltty.toml");

fn issue(src: &str) -> ConfigIssue {
    parse_config(src).unwrap_err()
}

fn unknown(path: &str, line: u32) -> UnknownKey {
    UnknownKey {
        path: path.to_string(),
        line,
    }
}

#[test]
fn empty_source_gives_the_defaults() {
    let c = parse_config("").unwrap();
    assert_eq!(c, Config::default());
    assert!(!c.status_bar.keep_system_bar);
    assert_eq!(c.theme.name, "gruvbox");
    assert!(c.widgets.is_empty());
    assert!(c.unknown_keys.is_empty());
}

#[test]
fn bundled_file_parses_with_default_stats_widget_and_no_unknown_keys() {
    let parsed = parse_config(BUNDLED).unwrap();
    let mut expected = Config::default();
    expected.widgets.push(WidgetConfig::new(WidgetKind::Stats));
    assert_eq!(parsed, expected);
}

#[test]
fn every_section_key_is_read() {
    let c = parse_config(
        r#"
[status_bar]
keep_system_bar = true

[theme]
name = "everforest"
"#,
    )
    .unwrap();
    assert!(c.status_bar.keep_system_bar);
    assert_eq!(c.theme.name, "everforest");
    assert!(c.unknown_keys.is_empty());
}

#[test]
fn unknown_keys_are_listed_with_path_and_line() {
    let c = parse_config("[status_bar]\nextra = []\n\n[theme]\nfont = \"x\"\n\n[plugins]\nx = 1\n")
        .unwrap();
    assert_eq!(
        c.unknown_keys,
        [
            unknown("status_bar.extra", 2),
            unknown("theme.font", 5),
            unknown("plugins", 7),
        ]
    );
}

#[test]
fn top_level_keys_are_unknown_too() {
    let c = parse_config("version = 2\n").unwrap();
    assert_eq!(c.unknown_keys, [unknown("version", 1)]);
}

#[test]
fn widget_tables_are_parsed_with_defaults_and_options() {
    let c = parse_config(
        r#"
[[widget]]
type = "stats"
title = "system"
stats = ["kernel", "os"]

[[widget]]
type = "stats"

[[widget]]
type = "app"
title = "proton calendar"
provider = "me.proton.android.calendar"
rows = 4
key = "a1b2c3"

[[widget]]
type = "list"
key = "t1a2b3"

[[widget]]
type = "list"
title = "groceries"
rows = 6
key = "s4c5d6"

[[widget]]
type = "screen-time"
rows = 5

[[widget]]
type = "folder"
rows = 4
items = ["com.termux.widget/a#0"]

[[widget]]
type = "folder"
items = ["com.termux.widget/b#0"]

[[widget]]
type = "folder"
title = "comms"
items = ["com.mail/com.mail.Main#0", "com.chat/com.chat.Main#0"]
"#,
    )
    .unwrap();
    assert!(c.unknown_keys.is_empty());
    assert_eq!(
        c.widgets,
        vec![
            WidgetConfig {
                title: Some("system".to_string()),
                shown_stats: vec![StatKey::Kernel, StatKey::Os],
                ..WidgetConfig::new(WidgetKind::Stats)
            },
            WidgetConfig::new(WidgetKind::Stats),
            WidgetConfig {
                title: Some("proton calendar".to_string()),
                rows: 4,
                app_widget_provider: Some("me.proton.android.calendar".to_string()),
                saved_data_key: Some("a1b2c3".to_string()),
                ..WidgetConfig::new(WidgetKind::App)
            },
            WidgetConfig {
                saved_data_key: Some("t1a2b3".to_string()),
                ..WidgetConfig::new(WidgetKind::List)
            },
            WidgetConfig {
                title: Some("groceries".to_string()),
                rows: 6,
                saved_data_key: Some("s4c5d6".to_string()),
                ..WidgetConfig::new(WidgetKind::List)
            },
            WidgetConfig {
                rows: 5,
                ..WidgetConfig::new(WidgetKind::ScreenTime)
            },
            WidgetConfig {
                rows: 4,
                folder_app_and_shortcut_ids: vec!["com.termux.widget/a#0".to_string()],
                ..WidgetConfig::new(WidgetKind::Folder)
            },
            WidgetConfig {
                folder_app_and_shortcut_ids: vec!["com.termux.widget/b#0".to_string()],
                ..WidgetConfig::new(WidgetKind::Folder)
            },
            WidgetConfig {
                title: Some("comms".to_string()),
                folder_app_and_shortcut_ids: vec![
                    "com.mail/com.mail.Main#0".to_string(),
                    "com.chat/com.chat.Main#0".to_string(),
                ],
                ..WidgetConfig::new(WidgetKind::Folder)
            },
        ]
    );
}

#[test]
fn widget_errors_report_their_line_and_reason() {
    let i = issue("\nwidget = 3\n");
    assert_eq!(i.line, 2);
    assert_eq!(i.reason, "widget: expected an array, got integer");

    let i = issue("widget = [\n  1\n]\n");
    assert_eq!(i.line, 2);
    assert_eq!(i.reason, "widget[0]: expected a table, got integer");

    let i = issue("\n[[widget]]\nrows = 3\n");
    assert_eq!(i.line, 2);
    assert_eq!(i.reason, "widget[0]: missing required key \"type\"");

    let i = issue("[[widget]]\ntype = \"weather\"\n");
    assert_eq!(i.line, 2);
    assert!(
        i.reason
            .starts_with("widget[0].type: unknown value \"weather\"")
    );

    let i = issue("[[widget]]\ntype = \"list\"\nrows = 0\n");
    assert_eq!(i.line, 3);
    assert!(
        i.reason
            .starts_with("widget[0].rows: expected an integer from 1 to 12")
    );

    let i = issue("[[widget]]\ntype = \"app\"\n");
    assert_eq!(i.line, 1);
    assert_eq!(i.reason, "widget[0]: app widget requires \"provider\"");

    let i = issue("[[widget]]\ntype = \"app\"\nprovider = \"\"\n");
    assert_eq!(i.line, 3);
    assert_eq!(i.reason, "widget[0].provider: must not be empty");

    let i = issue("[[widget]]\ntype = \"app\"\nprovider = \"com.a\"\nkey = \" \"\n");
    assert_eq!(i.line, 4);
    assert_eq!(i.reason, "widget[0].key: must not be empty");

    let i = issue("[[widget]]\ntype = \"list\"\ntitle = 4\n");
    assert_eq!(i.line, 3);
    assert_eq!(i.reason, "widget[0].title: expected a string, got integer");
}

#[test]
fn syntax_errors_give_the_line() {
    let i = issue("[theme]\nname = \"x\"\nstats = [\n");
    assert!(i.line >= 3, "{i:?}");
    assert!(!i.reason.is_empty());
    let i = issue("[theme]\n\nname = = true\n");
    assert_eq!(i.line, 3);
}

#[test]
fn wrong_types_give_the_line_and_reason() {
    let i = issue("[[widget]]\ntype = \"stats\"\nstats = \"os\"\n");
    assert_eq!(i.line, 3);
    assert_eq!(i.reason, "widget[0].stats: expected an array, got string");
    let i = issue("[status_bar]\nkeep_system_bar = \"no\"\n");
    assert_eq!(
        i.reason,
        "status_bar.keep_system_bar: expected a boolean, got string"
    );
    let i = issue("[theme]\nname = 1\n");
    assert_eq!(i.reason, "theme.name: expected a string, got integer");
    let i = issue("[[widget]]\ntype = \"stats\"\nstats = [1]\n");
    assert_eq!(i.reason, "widget[0].stats: expected a string, got integer");
}

#[test]
fn sections_must_be_tables() {
    let i = issue("\nstatus_bar = []\n");
    assert_eq!(i.line, 2);
    assert!(i.reason.starts_with("status_bar: expected a table"));
    assert!(
        issue("theme = \"x\"\n")
            .reason
            .starts_with("theme: expected a table")
    );
}

#[test]
fn unknown_names_give_the_element_line() {
    let i = issue("[[widget]]\ntype = \"stats\"\nstats = [\n  \"os\",\n  \"cpu\",\n]\n");
    assert_eq!(i.line, 5);
    assert!(
        i.reason
            .starts_with("widget[0].stats: unknown value \"cpu\""),
        "{i:?}"
    );
}

#[test]
fn crlf_line_endings_report_the_right_line() {
    let i = issue("[status_bar]\r\nkeep_system_bar = 1\r\n");
    assert_eq!(i.line, 2);
    assert!(i.reason.starts_with("status_bar.keep_system_bar"), "{i:?}");
}

#[test]
fn inline_tables_are_read_like_tables() {
    let i = issue("status_bar = { keep_system_bar = 1 }\n");
    assert_eq!(i.line, 1);
    assert!(i.reason.starts_with("status_bar.keep_system_bar"), "{i:?}");
    let c = parse_config("status_bar = { keep_system_bar = true }\n").unwrap();
    assert!(c.status_bar.keep_system_bar);
}

#[test]
fn unknown_keys_inside_widget_tables_are_listed() {
    let c = parse_config(
        "[[widget]]\ntype = \"list\"\nfoo = 1\nbaz = 4\n\n[[widget]]\ntype = \"app\"\nprovider = \"com.a\"\nbar = true\n",
    )
    .unwrap();
    assert_eq!(
        c.unknown_keys,
        [
            unknown("widget[0].foo", 3),
            unknown("widget[0].baz", 4),
            unknown("widget[1].bar", 9),
        ]
    );
}
