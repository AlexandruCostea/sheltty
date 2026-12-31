use crate::models::crab::CrabPixelKind;
use crate::validators::theme_validator::{
    COLOR_ROLES, SHELLS, require_font_size_from_10_to_24, require_hex_color,
    require_known_crab_pixel_and_color_role, require_known_shell,
    require_non_negative_style_number,
};
use toml::Value;

fn s(text: &str) -> Value {
    Value::String(text.to_string())
}

#[test]
fn hex_reads_both_cases() {
    assert_eq!(require_hex_color("accent", &s("#d8a657")), Ok(0xd8a657));
    assert_eq!(require_hex_color("accent", &s("#D8A657")), Ok(0xd8a657));
}

#[test]
fn hex_rejects_bad_forms_naming_role_and_value() {
    for bad in ["d8a657", "#da6", "#d8a657ff", "#d8a65z", ""] {
        let err = require_hex_color("accent", &s(bad)).unwrap_err();
        assert!(err.starts_with("colors.accent: expected #rrggbb"), "{err}");
        assert!(err.contains(bad), "{err}");
    }
    assert!(require_hex_color("accent", &Value::Integer(5)).is_err());
}

#[test]
fn style_number_accepts_non_negative_integers() {
    assert_eq!(
        require_non_negative_style_number("gap_dp", &Value::Integer(12)),
        Ok(12)
    );
    assert_eq!(
        require_non_negative_style_number("gap_dp", &Value::Integer(0)),
        Ok(0)
    );
}

#[test]
fn style_number_rejects_negative_and_non_integers() {
    let err = require_non_negative_style_number("gap_dp", &Value::Integer(-1)).unwrap_err();
    assert_eq!(err, "style.gap_dp: -1 is out of range");
    let err = require_non_negative_style_number("gap_dp", &s("x")).unwrap_err();
    assert!(
        err.starts_with("style.gap_dp: expected a whole number"),
        "{err}"
    );
}

#[test]
fn font_size_bounds() {
    for n in [10, 14, 24] {
        assert_eq!(
            require_font_size_from_10_to_24(&Value::Integer(n)),
            Ok(n as u32)
        );
    }
    for n in [9, 25, -1] {
        let err = require_font_size_from_10_to_24(&Value::Integer(n)).unwrap_err();
        assert!(err.contains("out of range (10 to 24)"), "{err}");
    }
    assert!(require_font_size_from_10_to_24(&Value::Float(14.5)).is_err());
}

#[test]
fn shell_name_accepts_the_six_shells() {
    assert_eq!(
        SHELLS,
        ["whelk", "acorn", "conch", "cup", "bottlecap", "pinecone"]
    );
    for shell in SHELLS {
        assert_eq!(require_known_shell(&s(shell)), Ok(shell.to_string()));
    }
}

#[test]
fn shell_name_rejects_others_naming_the_key() {
    let err = require_known_shell(&s("teapot")).unwrap_err();
    assert!(
        err.starts_with("style.shell: expected one of whelk, acorn"),
        "{err}"
    );
    assert!(err.contains("teapot"), "{err}");
    assert!(
        require_known_shell(&Value::Integer(1))
            .unwrap_err()
            .starts_with("style.shell")
    );
}

#[test]
fn crab_entry_accepts_every_pixel_and_role() {
    let pixels = [
        ("s", CrabPixelKind::Shell),
        ("d", CrabPixelKind::ShellLines),
        ("h", CrabPixelKind::Highlight),
        ("r", CrabPixelKind::Crab),
        ("o", CrabPixelKind::Claw),
        ("e", CrabPixelKind::Eyes),
        ("p", CrabPixelKind::Pupils),
        ("z", CrabPixelKind::Sleep),
        ("w", CrabPixelKind::Sweat),
        ("g", CrabPixelKind::Food),
        ("n", CrabPixelKind::Barnacles),
    ];
    for (letter, pixel) in pixels {
        for role in COLOR_ROLES {
            assert_eq!(
                require_known_crab_pixel_and_color_role(letter, &s(role)),
                Ok((pixel, role.to_string()))
            );
        }
    }
}

#[test]
fn crab_entry_rejects_bad_pixels_and_roles() {
    for bad in [".", "q", "ss", ""] {
        let err = require_known_crab_pixel_and_color_role(bad, &s("muted")).unwrap_err();
        assert!(
            err.starts_with(&format!(
                "crab.{bad}: expected one of the characters sdhroepzwgn"
            )),
            "{err}"
        );
    }
    let err = require_known_crab_pixel_and_color_role("s", &s("purple")).unwrap_err();
    assert!(
        err.starts_with("crab.s: expected one of background, surface"),
        "{err}"
    );
    assert!(err.contains("purple"), "{err}");
    assert!(require_known_crab_pixel_and_color_role("s", &Value::Integer(1)).is_err());
}
