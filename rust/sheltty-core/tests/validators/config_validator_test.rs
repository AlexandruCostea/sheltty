use crate::models::widget::{StatKey, WidgetKind};
use crate::validators::config_validator as v;
use toml::de::{DeTable, DeValue};

fn with<T>(src: &str, f: impl FnOnce(&DeValue) -> T) -> T {
    let text = format!("x = {src}");
    let table = DeTable::parse(&text).unwrap();
    f(table.get_ref().get("x").unwrap().get_ref())
}

#[test]
fn string_and_boolean_read_their_type() {
    assert_eq!(
        with("\"a\"", |x| v::require_string("p", x)),
        Ok("a".to_string())
    );
    assert_eq!(with("true", |x| v::require_boolean("p", x)), Ok(true));
}

#[test]
fn wrong_types_name_the_path_and_the_type() {
    assert_eq!(
        with("1", |x| v::require_string("theme.name", x)),
        Err("theme.name: expected a string, got integer".to_string())
    );
    assert_eq!(
        with("\"a\"", |x| v::require_boolean(
            "status_bar.keep_system_bar",
            x
        )),
        Err("status_bar.keep_system_bar: expected a boolean, got string".to_string())
    );
    assert_eq!(
        with("\"a\"", |x| v::require_array("widget[0].stats", x)
            .map(|_| ())),
        Err("widget[0].stats: expected an array, got string".to_string())
    );
}

#[test]
fn array_gives_its_items() {
    assert_eq!(
        with("[1, 2]", |x| v::require_array("p", x).map(<[_]>::len)),
        Ok(2)
    );
}

#[test]
fn stat_keys_parse() {
    let names = [
        ("os", StatKey::Os),
        ("kernel", StatKey::Kernel),
        ("uptime", StatKey::Uptime),
        ("battery", StatKey::Battery),
        ("memory", StatKey::Memory),
        ("storage", StatKey::Storage),
        ("apps", StatKey::Apps),
        ("theme", StatKey::Theme),
    ];
    for (name, key) in names {
        assert_eq!(
            with(&format!("\"{name}\""), |x| v::require_known_stat("p", x)),
            Ok(key)
        );
    }
}

#[test]
fn unknown_names_list_the_choices() {
    assert_eq!(
        with("\"cpu\"", |x| v::require_known_stat("widget[0].stats", x)),
        Err("widget[0].stats: unknown value \"cpu\", expected one of os, kernel, uptime, battery, memory, storage, apps, theme".to_string())
    );
    assert!(with("3", |x| v::require_known_stat("p", x)).is_err());
}

#[test]
fn non_empty_string_rejects_blank_or_non_string() {
    assert_eq!(
        with("\"com.example\"", |x| v::require_non_empty_string("p", x)),
        Ok("com.example".to_string())
    );
    assert_eq!(
        with("\"   \"", |x| v::require_non_empty_string(
            "widget[0].provider",
            x
        )),
        Err("widget[0].provider: must not be empty".to_string())
    );
    assert_eq!(
        with("1", |x| v::require_non_empty_string(
            "widget[0].provider",
            x
        )),
        Err("widget[0].provider: expected a string, got integer".to_string())
    );
}

#[test]
fn widget_rows_enforce_type_and_range() {
    assert_eq!(with("1", |x| v::require_rows_from_1_to_12("p", x)), Ok(1));
    assert_eq!(with("12", |x| v::require_rows_from_1_to_12("p", x)), Ok(12));
    assert_eq!(
        with("0x0a", |x| v::require_rows_from_1_to_12("p", x)),
        Ok(10)
    );

    assert_eq!(
        with("0", |x| v::require_rows_from_1_to_12("widget[0].rows", x)),
        Err("widget[0].rows: expected an integer from 1 to 12, got 0".to_string())
    );
    assert_eq!(
        with("13", |x| v::require_rows_from_1_to_12("widget[0].rows", x)),
        Err("widget[0].rows: expected an integer from 1 to 12, got 13".to_string())
    );
    assert_eq!(
        with("-1", |x| v::require_rows_from_1_to_12("widget[0].rows", x)),
        Err("widget[0].rows: expected an integer from 1 to 12, got -1".to_string())
    );
    assert_eq!(
        with("\"3\"", |x| v::require_rows_from_1_to_12(
            "widget[0].rows",
            x
        )),
        Err("widget[0].rows: expected an integer, got string".to_string())
    );
}

#[test]
fn widget_kinds_parse() {
    let kinds = [
        ("stats", WidgetKind::Stats),
        ("list", WidgetKind::List),
        ("screen-time", WidgetKind::ScreenTime),
        ("folder", WidgetKind::Folder),
        ("app", WidgetKind::App),
    ];
    for (name, kind) in kinds {
        assert_eq!(
            with(&format!("\"{name}\""), |x| v::require_known_widget_kind(
                "p", x
            )),
            Ok(kind)
        );
    }
    assert!(with("\"weather\"", |x| v::require_known_widget_kind("p", x)).is_err());
}
