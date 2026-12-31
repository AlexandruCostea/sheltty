use crate::models::crab::{CrabPixelKind, Sprite};

pub const PIXEL_CHARACTERS: [(char, CrabPixelKind); 11] = [
    ('s', CrabPixelKind::Shell),
    ('d', CrabPixelKind::ShellLines),
    ('h', CrabPixelKind::Highlight),
    ('r', CrabPixelKind::Crab),
    ('o', CrabPixelKind::Claw),
    ('e', CrabPixelKind::Eyes),
    ('p', CrabPixelKind::Pupils),
    ('z', CrabPixelKind::Sleep),
    ('w', CrabPixelKind::Sweat),
    ('g', CrabPixelKind::Food),
    ('n', CrabPixelKind::Barnacles),
];

fn pixel_kind_for_character(c: char) -> Option<CrabPixelKind> {
    if c == '.' {
        return Some(CrabPixelKind::Empty);
    }
    PIXEL_CHARACTERS
        .iter()
        .find(|(p, _)| *p == c)
        .map(|(_, r)| *r)
}

fn parse_layer_size_and_pixels(
    index: usize,
    text: &str,
) -> Result<(usize, usize, Vec<CrabPixelKind>), String> {
    let mut width = 0;
    let mut height = 0;
    let mut pixels = Vec::new();
    for (row, line) in text.lines().enumerate() {
        let mut len = 0;
        for (column, c) in line.chars().enumerate() {
            let pixel = pixel_kind_for_character(c).ok_or_else(|| {
                format!("layer {index}: unknown character {c:?} at row {row}, column {column}")
            })?;
            pixels.push(pixel);
            len += 1;
        }
        if row == 0 {
            if len == 0 {
                return Err(format!("layer {index} row 0 is empty"));
            }
            width = len;
        } else if len != width {
            return Err(format!(
                "layer {index}: row {row} has {len} pixels, expected {width}"
            ));
        }
        height += 1;
    }
    if width == 0 {
        return Err(format!("layer {index} is empty"));
    }
    Ok((width, height, pixels))
}

pub fn stack_layers_into_sprite(layers: &[String]) -> Result<Sprite, String> {
    let mut sprite: Option<(usize, usize, Vec<CrabPixelKind>)> = None;
    for (index, text) in layers.iter().enumerate() {
        let (width, height, pixels) = parse_layer_size_and_pixels(index, text)?;
        match sprite.as_mut() {
            None => sprite = Some((width, height, pixels)),
            Some((w, h, base)) => {
                if (*w, *h) != (width, height) {
                    return Err(format!(
                        "layer {index} is {width}x{height}, expected {w}x{h}"
                    ));
                }
                for (below, above) in base.iter_mut().zip(pixels) {
                    if above != CrabPixelKind::Empty {
                        *below = above;
                    }
                }
            }
        }
    }
    let (width, height, pixels) = sprite.ok_or_else(|| "no layers".to_string())?;
    Ok(Sprite {
        width: width as u32,
        height: height as u32,
        pixels,
    })
}

pub fn stack_layer_sets_into_sprites(sets: &[Vec<String>]) -> Result<Vec<Sprite>, String> {
    sets.iter()
        .enumerate()
        .map(|(index, layers)| {
            stack_layers_into_sprite(layers).map_err(|reason| format!("set {index}: {reason}"))
        })
        .collect()
}
