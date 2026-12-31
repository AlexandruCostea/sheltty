use crate::api::{CoreError, parse_theme};

use crate::tests::common::{GRUVBOX, minimal};

#[test]
fn parse_theme_returns_the_parsed_theme() {
    let t = parse_theme(GRUVBOX.to_string()).unwrap();
    assert_eq!(t.name, "gruvbox");
    assert_eq!(t.colors.accent, 0xd8a657);
}

#[test]
fn parse_theme_maps_the_reason_into_invalid_theme() {
    let src = minimal("").replace("accent = \"#d8a657\"\n", "");
    let err = parse_theme(src).unwrap_err();
    let CoreError::InvalidTheme { reason } = &err else {
        panic!("wrong variant: {err:?}");
    };
    assert_eq!(reason, "missing color role accent");
    assert_eq!(err.to_string(), "invalid theme: missing color role accent");
}
