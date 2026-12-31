use crate::models::crab::CrabPixelKind::*;
use crate::services::crab_sprite_service::{
    stack_layer_sets_into_sprites, stack_layers_into_sprite,
};
use crate::validators::theme_validator::SHELLS;

use crate::tests::common::{MOODS, crab_layer};

fn layers(names: &[&str]) -> Vec<String> {
    names.iter().map(|n| crab_layer(n)).collect()
}

fn s(texts: &[&str]) -> Vec<String> {
    texts.iter().map(|t| t.to_string()).collect()
}

fn error(texts: &[&str]) -> String {
    stack_layers_into_sprite(&s(texts)).unwrap_err()
}

#[test]
fn every_character_has_its_pixel_kind() {
    let sprite = stack_layers_into_sprite(&s(&["sdhroepzwgn."])).unwrap();
    assert_eq!((sprite.width, sprite.height), (12, 1));
    assert_eq!(
        sprite.pixels,
        [
            Shell, ShellLines, Highlight, Crab, Claw, Eyes, Pupils, Sleep, Sweat, Food, Barnacles,
            Empty
        ]
    );
}

#[test]
fn later_layers_win_where_they_are_not_empty() {
    let sprite = stack_layers_into_sprite(&s(&["ss.\nss.", "..r\n.r."])).unwrap();
    assert_eq!((sprite.width, sprite.height), (3, 2));
    assert_eq!(sprite.pixels, [Shell, Shell, Crab, Shell, Crab, Empty]);
}

#[test]
fn each_set_of_layers_gives_its_sprite_in_order() {
    let sprites = stack_layer_sets_into_sprites(&[s(&["s."]), s(&["ss.", "..r"])]).unwrap();
    assert_eq!(sprites.len(), 2);
    assert_eq!(sprites[0].pixels, [Shell, Empty]);
    assert_eq!(sprites[1].pixels, [Shell, Shell, Crab]);
}

#[test]
fn trailing_newlines_and_crlf_are_ignored() {
    let sprite = stack_layers_into_sprite(&s(&["s.\r\n"])).unwrap();
    assert_eq!((sprite.width, sprite.height), (2, 1));
}

#[test]
fn empty_list_is_rejected() {
    assert!(error(&[]).contains("no layers"));
}

#[test]
fn empty_layer_is_rejected() {
    assert!(error(&["s", ""]).contains("layer 1 is empty"));
    assert!(error(&["\n\n"]).contains("layer 0 row 0 is empty"));
    assert!(error(&["s", "\nss"]).contains("layer 1 row 0 is empty"));
}

#[test]
fn ragged_row_is_rejected() {
    let e = error(&["ss\ns"]);
    assert!(e.contains("layer 0") && e.contains("row 1"), "{e}");
}

#[test]
fn size_mismatch_is_rejected() {
    let e = error(&["ss\nss", "ss"]);
    assert!(
        e.contains("layer 1") && e.contains("2x1") && e.contains("2x2"),
        "{e}"
    );
    let e = error(&["ss", "sss"]);
    assert!(e.contains("layer 1"), "{e}");
}

#[test]
fn unknown_character_is_rejected_with_its_place() {
    let e = error(&["ss\ns?"]);
    assert!(
        e.contains('?') && e.contains("layer 0") && e.contains("row 1") && e.contains("column 1"),
        "{e}"
    );
}

#[test]
fn every_layer_file_is_18_by_13_with_its_own_alphabet() {
    let check = |name: &str, alphabet: &str| {
        let text = crab_layer(name);
        let rows: Vec<&str> = text.lines().collect();
        assert_eq!(rows.len(), 13, "{name}");
        for row in rows {
            assert_eq!(row.chars().count(), 18, "{name}: {row}");
            assert!(
                row.chars().all(|c| c == '.' || alphabet.contains(c)),
                "{name}: {row}"
            );
        }
    };
    for shell in SHELLS {
        check(&format!("shell-{shell}"), "sdh");
    }
    for mood in MOODS {
        check(&format!("mood-{mood}"), "roepzwg");
    }
    check("barnacles", "nd");
}

#[test]
fn every_shell_stacks_with_every_mood_with_and_without_barnacles() {
    for shell in SHELLS {
        for mood in MOODS {
            let base = [format!("shell-{shell}"), format!("mood-{mood}")];
            let base: Vec<&str> = base.iter().map(String::as_str).collect();
            let plain = stack_layers_into_sprite(&layers(&base)).unwrap();
            assert_eq!((plain.width, plain.height), (18, 13), "{shell} {mood}");
            let mut with: Vec<&str> = base.clone();
            with.push("barnacles");
            let grown = stack_layers_into_sprite(&layers(&with)).unwrap();
            assert_eq!(grown.pixels.len(), 18 * 13);
            assert!(grown.pixels.contains(&Barnacles), "{shell} {mood}");
            assert!(!plain.pixels.contains(&Barnacles));
        }
    }
}

#[test]
fn barnacles_touch_every_shell() {
    let barnacles = stack_layers_into_sprite(&layers(&["barnacles"])).unwrap();
    for shell in SHELLS {
        let base = stack_layers_into_sprite(&layers(&[&format!("shell-{shell}")])).unwrap();
        let touches = base
            .pixels
            .iter()
            .zip(&barnacles.pixels)
            .any(|(below, above)| *below != Empty && *above != Empty);
        assert!(touches, "{shell}");
    }
}

#[test]
fn stack_layer_sets_into_sprites_reports_the_first_failing_set_index() {
    let err = stack_layer_sets_into_sprites(&[s(&["s"]), s(&["x"]), Vec::new()]).unwrap_err();
    assert!(err.starts_with("set 1: layer 0: unknown character"));
}

#[test]
fn stack_layer_sets_into_sprites_of_nothing_is_empty() {
    assert!(stack_layer_sets_into_sprites(&[]).unwrap().is_empty());
}
