#[derive(Debug, Clone, PartialEq, Eq, uniffi::Enum)]
pub enum Command {
    Crab,
    Theme,
    Widgets,
    Settings,
    Config,
    Reload,
    Shortcuts,
    About,
    Privacy,
    Unknown { name: String },
}
