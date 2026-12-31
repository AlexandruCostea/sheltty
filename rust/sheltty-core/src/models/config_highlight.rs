#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ConfigHighlightKind {
    Table,
    Key,
    Text,
    Number,
    Comment,
    Punctuation,
}

/// Character (Unicode scalar) half-open range `[start, end)` on one line of `sheltty.toml`.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ConfigHighlightSpan {
    pub start: u32,
    pub end: u32,
    pub kind: ConfigHighlightKind,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct HighlightedConfigLine {
    pub number: u32,
    pub spans: Vec<ConfigHighlightSpan>,
    pub unknown: bool,
}
