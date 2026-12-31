use crate::models::crab::CrabPixelKind;
use crate::models::theme::ThemeStyle;
use crate::services::theme_service::parse_theme;
use crate::validators::theme_validator::COLOR_ROLES;

use crate::tests::common::{GRUVBOX, minimal, parsed};

#[test]
fn gruvbox_parses_to_its_palette() {
    let t = parsed(GRUVBOX);
    let c = t.colors;
    assert_eq!(t.name, "gruvbox");
    assert_eq!(c.background, 0x282828);
    assert_eq!(c.surface, 0x1d2021);
    assert_eq!(c.foreground, 0xd4be98);
    assert_eq!(c.muted, 0xb2a38d);
    assert_eq!(c.dim, 0x5a524c);
    assert_eq!(c.border, 0x45403d);
    assert_eq!(c.accent, 0xd8a657);
    assert_eq!(c.on_accent, 0x282828);
    assert_eq!(c.accent2, 0x89b482);
    assert_eq!(c.selection, 0x3c3836);
    assert_eq!(c.good, 0xa9b665);
    assert_eq!(c.warning, 0xe78a4e);
    assert_eq!(c.critical, 0xea6962);
    assert_eq!(
        t.style,
        ThemeStyle {
            border_dp: 1,
            corner_dp: 0,
            gap_dp: 8,
            font_size: 14,
            shell: "whelk".to_string(),
        }
    );
}

#[test]
fn a_missing_color_role_is_named() {
    for role in COLOR_ROLES.iter().filter(|role| **role != "on_accent") {
        let src = minimal("").replace(&format!("\n{role} = "), "\nx = ");
        assert_eq!(
            parse_theme(&src).unwrap_err(),
            format!("missing color role {role}")
        );
    }
}

#[test]
fn on_accent_defaults_to_background() {
    let t = parsed(&minimal(""));
    assert_eq!(t.colors.on_accent, t.colors.background);
    let src = minimal("").replace("[colors]", "[colors]\non_accent = \"#000000\"");
    assert_eq!(parsed(&src).colors.on_accent, 0);
}

#[test]
fn a_missing_style_setting_is_named() {
    for key in ["border_dp", "corner_dp", "gap_dp", "font_size", "shell"] {
        let src = minimal("").replace(&format!("\n{key} = "), "\nx = ");
        assert_eq!(
            parse_theme(&src).unwrap_err(),
            format!("missing style.{key}")
        );
    }
}

#[test]
fn every_style_setting_is_read() {
    let src = minimal("")
        .replace("border_dp = 1", "border_dp = 2")
        .replace("corner_dp = 0", "corner_dp = 4")
        .replace("gap_dp = 8", "gap_dp = 6")
        .replace("font_size = 14", "font_size = 16")
        .replace("\"whelk\"", "\"cup\"");
    assert_eq!(
        parsed(&src).style,
        ThemeStyle {
            border_dp: 2,
            corner_dp: 4,
            gap_dp: 6,
            font_size: 16,
            shell: "cup".to_string(),
        }
    );
}

#[test]
fn a_bad_value_is_refused_naming_its_setting() {
    for (good, bad, setting) in [
        ("accent = \"#d8a657\"", "accent = \"gold\"", "colors.accent"),
        ("[colors]", "[colors]\non_accent = 5", "colors.on_accent"),
        ("gap_dp = 8", "gap_dp = -1", "style.gap_dp"),
        ("font_size = 14", "font_size = 9", "style.font_size"),
        ("\"whelk\"", "\"teapot\"", "style.shell"),
        ("[style]", "[crab]\ns = \"purple\"\n[style]", "crab.s"),
    ] {
        let err = parse_theme(&minimal("").replace(good, bad)).unwrap_err();
        assert!(err.starts_with(setting), "{err}");
    }
}

#[test]
fn unknown_keys_are_ignored() {
    let plain = parsed(&minimal(""));
    assert_eq!(parsed(&minimal("font = \"x\"\n[extra]\nx = 1\n")), plain);
}

#[test]
fn style_must_be_present_and_a_table() {
    let without_style = minimal("").replace("[style]", "[other]");
    assert_eq!(
        parse_theme(&without_style).unwrap_err(),
        "missing [style] table"
    );
    let src = without_style.replace("name = \"t\"", "name = \"t\"\nstyle = 3");
    let err = parse_theme(&src).unwrap_err();
    assert!(err.contains("style: expected a table"), "{err}");
}

#[test]
fn invalid_toml_is_reported() {
    let err = parse_theme("name = ").unwrap_err();
    assert!(err.starts_with("not valid TOML"), "{err}");
}

#[test]
fn name_must_be_present_and_a_string() {
    assert_eq!(parse_theme("[colors]\n").unwrap_err(), "missing name");
    let err = parse_theme("name = 3\n").unwrap_err();
    assert!(err.contains("name: expected a string"), "{err}");
}

#[test]
fn colors_must_be_present_and_a_table() {
    assert_eq!(
        parse_theme("name = \"t\"\n").unwrap_err(),
        "missing [colors] table"
    );
    let err = parse_theme("name = \"t\"\ncolors = 1\n").unwrap_err();
    assert!(err.contains("colors: expected a table"), "{err}");
}

#[test]
fn crab_defaults_to_empty_and_reads_its_pairs() {
    assert!(parsed(&minimal("")).crab_colors.is_empty());
    let t = parsed(&minimal("[crab]\nh = \"muted\"\ns = \"foreground\"\n"));
    let pairs: Vec<_> = t
        .crab_colors
        .iter()
        .map(|m| (m.pixel, &*m.color_role))
        .collect();
    assert_eq!(
        pairs,
        [
            (CrabPixelKind::Highlight, "muted"),
            (CrabPixelKind::Shell, "foreground")
        ]
    );
}

#[test]
fn crab_must_be_a_table() {
    let src = minimal("").replace("name = \"t\"", "name = \"t\"\ncrab = 3");
    let err = parse_theme(&src).unwrap_err();
    assert!(err.contains("crab: expected a table"), "{err}");
}
