use crate::models::crab::CrabPixelKind;

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ThemeColors {
    pub background: u32,
    pub surface: u32,
    pub foreground: u32,
    pub muted: u32,
    pub dim: u32,
    pub border: u32,
    pub accent: u32,
    pub on_accent: u32,
    pub accent2: u32,
    pub selection: u32,
    pub good: u32,
    pub warning: u32,
    pub critical: u32,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ThemeStyle {
    pub border_dp: u32,
    pub corner_dp: u32,
    pub gap_dp: u32,
    pub font_size: u32,
    pub shell: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CrabPixelColor {
    pub pixel: CrabPixelKind,
    pub color_role: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct Theme {
    pub name: String,
    pub colors: ThemeColors,
    pub style: ThemeStyle,
    pub crab_colors: Vec<CrabPixelColor>,
}
