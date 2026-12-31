#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SearchEntryKind {
    App,
    Shortcut,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SearchEntry {
    pub id: String,
    pub label: String,
    pub kind: SearchEntryKind,
    pub launch_count: u32,
    pub last_launched_ms: u64,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MatchedEntry {
    pub id: String,
    pub label: String,
    pub kind: SearchEntryKind,
    pub matched_char_indices: Vec<u32>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MatchedCommand {
    pub name_without_colon: String,
    pub matched_char_indices: Vec<u32>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SearchResults {
    #[uniffi(default = [])]
    pub recent_entries: Vec<MatchedEntry>,
    #[uniffi(default = [])]
    pub entries: Vec<MatchedEntry>,
    #[uniffi(default = [])]
    pub commands: Vec<MatchedCommand>,
}
