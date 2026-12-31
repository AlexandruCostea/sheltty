//! Every theme in `themes/` must follow the eye comfort rules in docs/DESIGN.md.

use crate::models::theme::Theme;
use crate::tests::common::parsed;

fn bundled_themes() -> Vec<Theme> {
    let folder = concat!(env!("CARGO_MANIFEST_DIR"), "/../../themes");
    std::fs::read_dir(folder)
        .unwrap()
        .map(|entry| entry.unwrap().path())
        .filter(|path| {
            path.extension()
                .is_some_and(|extension| extension == "toml")
        })
        .map(|path| parsed(&std::fs::read_to_string(path).unwrap()))
        .collect()
}

fn split_rgb_to_unit_range(rgb: u32) -> [f64; 3] {
    [16, 8, 0].map(|shift| f64::from((rgb >> shift) as u8) / 255.0)
}

fn wcag_relative_luminance(rgb: u32) -> f64 {
    let [r, g, b] = split_rgb_to_unit_range(rgb).map(|channel| {
        if channel <= 0.04045 {
            channel / 12.92
        } else {
            ((channel + 0.055) / 1.055).powf(2.4)
        }
    });
    0.2126 * r + 0.7152 * g + 0.0722 * b
}

fn wcag_contrast_ratio(a: u32, b: u32) -> f64 {
    let (a, b) = (wcag_relative_luminance(a), wcag_relative_luminance(b));
    (a.max(b) + 0.05) / (a.min(b) + 0.05)
}

fn is_saturated_blue(rgb: u32) -> bool {
    let [r, g, b] = split_rgb_to_unit_range(rgb);
    let (max, min) = (r.max(g).max(b), r.min(g).min(b));
    if max == min || b < max {
        return false;
    }
    let hue = 240.0 + 60.0 * (r - g) / (max - min);
    let saturation = (max - min) / (1.0 - (max + min - 1.0).abs());
    (190.0..=250.0).contains(&hue) && saturation > 0.40
}

#[test]
fn contrast_is_21_for_black_on_white_and_1_for_equal_colors() {
    assert!((wcag_contrast_ratio(0x000000, 0xffffff) - 21.0).abs() < 1e-9);
    assert_eq!(wcag_contrast_ratio(0xd8a657, 0xd8a657), 1.0);
}

#[test]
fn only_strong_blues_are_saturated_blue() {
    for blue in [0x0050ff, 0x80a0ff, 0x2030c0] {
        assert!(is_saturated_blue(blue), "{blue:06x}");
    }
    for other in [0x6080a0, 0x808080, 0xff0000, 0x00ff00, 0x8000ff] {
        assert!(!is_saturated_blue(other), "{other:06x}");
    }
}

#[test]
fn bundled_themes_are_easy_on_the_eyes() {
    let themes = bundled_themes();
    assert!(!themes.is_empty());
    for Theme { name, colors, .. } in themes {
        let body = wcag_contrast_ratio(colors.foreground, colors.background);
        assert!((7.0..=12.0).contains(&body), "{name}: text is {body:.2}:1");

        let readable = [
            ("muted", colors.muted),
            ("accent", colors.accent),
            ("accent2", colors.accent2),
            ("good", colors.good),
            ("warning", colors.warning),
            ("critical", colors.critical),
        ];
        let on_background = readable.map(|(role, color)| (role, color, colors.background));
        let on_surface = readable.map(|(role, color)| (role, color, colors.surface));
        let others = [
            ("on_accent", colors.on_accent, colors.accent),
            ("muted on selection", colors.muted, colors.selection),
        ];
        for (role, color, ground) in on_background.into_iter().chain(on_surface).chain(others) {
            let ratio = wcag_contrast_ratio(color, ground);
            assert!(
                ratio >= 4.5,
                "{name}: {role} is {ratio:.2}:1 on {ground:06x}"
            );
        }

        let may_be_blue = [("border", colors.border), ("selection", colors.selection)];
        let not_blue = [
            ("background", colors.background),
            ("surface", colors.surface),
            ("foreground", colors.foreground),
            ("dim", colors.dim),
            ("on_accent", colors.on_accent),
        ];
        for (role, color) in readable.into_iter().chain(not_blue) {
            assert!(!is_saturated_blue(color), "{name}: {role} is a strong blue");
        }
        for (role, color) in readable.into_iter().chain(not_blue).chain(may_be_blue) {
            assert!(
                color != 0x000000 && color != 0xffffff,
                "{name}: {role} is pure black or white"
            );
        }
    }
}
