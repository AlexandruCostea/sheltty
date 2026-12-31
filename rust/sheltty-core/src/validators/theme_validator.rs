use toml::Value;

use crate::models::crab::CrabPixelKind;
use crate::services::crab_sprite_service::PIXEL_CHARACTERS;

pub fn require_hex_color(role: &str, value: &Value) -> Result<u32, String> {
    value
        .as_str()
        .and_then(|s| s.strip_prefix('#'))
        .filter(|digits| digits.len() == 6)
        .and_then(|digits| {
            digits
                .chars()
                .try_fold(0u32, |acc, c| Some(acc * 16 + c.to_digit(16)?))
        })
        .ok_or_else(|| format!("colors.{role}: expected #rrggbb, got {value}"))
}

fn require_whole_number(key: &str, value: &Value) -> Result<i64, String> {
    value
        .as_integer()
        .ok_or_else(|| format!("style.{key}: expected a whole number, got {value}"))
}

pub fn require_non_negative_style_number(key: &str, value: &Value) -> Result<u32, String> {
    let n = require_whole_number(key, value)?;
    u32::try_from(n).map_err(|_| format!("style.{key}: {n} is out of range"))
}

pub fn require_font_size_from_10_to_24(value: &Value) -> Result<u32, String> {
    let n = require_whole_number("font_size", value)?;
    u32::try_from(n)
        .ok()
        .filter(|v| (10..=24).contains(v))
        .ok_or_else(|| format!("style.font_size: {n} is out of range (10 to 24)"))
}

fn require_one_of(path: &str, value: &Value, names: &[&str]) -> Result<String, String> {
    value
        .as_str()
        .filter(|s| names.contains(s))
        .map(str::to_string)
        .ok_or_else(|| format!("{path}: expected one of {}, got {value}", names.join(", ")))
}

pub const SHELLS: [&str; 6] = ["whelk", "acorn", "conch", "cup", "bottlecap", "pinecone"];

pub fn require_known_shell(value: &Value) -> Result<String, String> {
    require_one_of("style.shell", value, &SHELLS)
}

pub const COLOR_ROLES: [&str; 13] = [
    "background",
    "surface",
    "foreground",
    "muted",
    "dim",
    "border",
    "accent",
    "on_accent",
    "accent2",
    "selection",
    "good",
    "warning",
    "critical",
];

pub fn require_known_crab_pixel_and_color_role(
    pixel: &str,
    value: &Value,
) -> Result<(CrabPixelKind, String), String> {
    let (_, known) = PIXEL_CHARACTERS
        .iter()
        .find(|(c, _)| pixel.chars().eq([*c]))
        .ok_or_else(|| {
            let all: String = PIXEL_CHARACTERS.iter().map(|(c, _)| *c).collect();
            format!("crab.{pixel}: expected one of the characters {all}")
        })?;
    Ok((
        *known,
        require_one_of(&format!("crab.{pixel}"), value, &COLOR_ROLES)?,
    ))
}
