pub const DEFAULT_ROWS: u32 = 3;

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum StatKey {
    Os,
    Kernel,
    Uptime,
    Battery,
    Memory,
    Storage,
    Apps,
    Theme,
}

impl StatKey {
    pub fn name_in_config(self) -> &'static str {
        match self {
            Self::Os => "os",
            Self::Kernel => "kernel",
            Self::Uptime => "uptime",
            Self::Battery => "battery",
            Self::Memory => "memory",
            Self::Storage => "storage",
            Self::Apps => "apps",
            Self::Theme => "theme",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum WidgetKind {
    Stats,
    List,
    ScreenTime,
    Folder,
    App,
}

impl WidgetKind {
    pub fn name_in_config(self) -> &'static str {
        match self {
            Self::Stats => "stats",
            Self::List => "list",
            Self::ScreenTime => "screen-time",
            Self::Folder => "folder",
            Self::App => "app",
        }
    }

    pub fn has_key(self) -> bool {
        matches!(self, Self::App | Self::List)
    }
}

pub fn default_stats() -> Vec<StatKey> {
    vec![
        StatKey::Os,
        StatKey::Uptime,
        StatKey::Battery,
        StatKey::Memory,
        StatKey::Storage,
        StatKey::Apps,
        StatKey::Theme,
    ]
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct WidgetConfig {
    pub kind: WidgetKind,
    pub title: Option<String>,
    pub rows: u32,
    pub app_widget_provider: Option<String>,
    pub saved_data_key: Option<String>,
    pub folder_app_and_shortcut_ids: Vec<String>,
    pub shown_stats: Vec<StatKey>,
}

impl WidgetConfig {
    pub fn new(kind: WidgetKind) -> Self {
        Self {
            kind,
            title: None,
            rows: DEFAULT_ROWS,
            app_widget_provider: None,
            saved_data_key: None,
            folder_app_and_shortcut_ids: Vec::new(),
            shown_stats: if kind == WidgetKind::Stats {
                default_stats()
            } else {
                Vec::new()
            },
        }
    }
}
