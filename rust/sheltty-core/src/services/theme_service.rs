use toml::{Table, Value};

use crate::models::theme::{CrabPixelColor, Theme, ThemeColors, ThemeStyle};
use crate::validators::theme_validator::{
    require_font_size_from_10_to_24, require_hex_color, require_known_crab_pixel_and_color_role,
    require_known_shell, require_non_negative_style_number,
};

pub fn parse_theme(source: &str) -> Result<Theme, String> {
    let root: Table = source.parse().map_err(|e| format!("not valid TOML: {e}"))?;
    let name = match root.get("name") {
        Some(Value::String(s)) => s.clone(),
        Some(v) => return Err(format!("name: expected a string, got {v}")),
        None => return Err("missing name".to_string()),
    };
    Ok(Theme {
        name,
        colors: parse_colors(required_table(&root, "colors")?)?,
        style: parse_style(required_table(&root, "style")?)?,
        crab_colors: parse_crab_colors(optional_table(&root, "crab")?)?,
    })
}

fn optional_table<'a>(root: &'a Table, key: &str) -> Result<Option<&'a Table>, String> {
    root.get(key)
        .map(|v| {
            v.as_table()
                .ok_or_else(|| format!("{key}: expected a table, got {v}"))
        })
        .transpose()
}

fn required_table<'a>(root: &'a Table, key: &str) -> Result<&'a Table, String> {
    optional_table(root, key)?.ok_or_else(|| format!("missing [{key}] table"))
}

fn parse_colors(table: &Table) -> Result<ThemeColors, String> {
    let color = |role: &str| {
        let value = table
            .get(role)
            .ok_or_else(|| format!("missing color role {role}"))?;
        require_hex_color(role, value)
    };
    let background = color("background")?;
    Ok(ThemeColors {
        background,
        surface: color("surface")?,
        foreground: color("foreground")?,
        muted: color("muted")?,
        dim: color("dim")?,
        border: color("border")?,
        accent: color("accent")?,
        on_accent: match table.get("on_accent") {
            Some(value) => require_hex_color("on_accent", value)?,
            None => background,
        },
        accent2: color("accent2")?,
        selection: color("selection")?,
        good: color("good")?,
        warning: color("warning")?,
        critical: color("critical")?,
    })
}

fn parse_crab_colors(table: Option<&Table>) -> Result<Vec<CrabPixelColor>, String> {
    table
        .into_iter()
        .flatten()
        .map(|(pixel, color_role)| {
            let (pixel, color_role) = require_known_crab_pixel_and_color_role(pixel, color_role)?;
            Ok(CrabPixelColor { pixel, color_role })
        })
        .collect()
}

fn parse_style(table: &Table) -> Result<ThemeStyle, String> {
    let setting = |key: &str| table.get(key).ok_or_else(|| format!("missing style.{key}"));
    let size = |key: &str| require_non_negative_style_number(key, setting(key)?);
    Ok(ThemeStyle {
        border_dp: size("border_dp")?,
        corner_dp: size("corner_dp")?,
        gap_dp: size("gap_dp")?,
        font_size: require_font_size_from_10_to_24(setting("font_size")?)?,
        shell: require_known_shell(setting("shell")?)?,
    })
}
