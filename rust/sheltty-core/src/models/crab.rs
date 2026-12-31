#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CrabMood {
    Asleep,
    Hiding,
    Hot,
    Tired,
    Eating,
    Idle,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CrabStateInput {
    pub hour: u8,
    pub dnd: bool,
    pub online: bool,
    pub battery_temp_tenths_c: i32,
    pub battery_percent: u8,
    pub charging: bool,
    pub uptime_ms: u64,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CrabState {
    pub mood: CrabMood,
    pub barnacles: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CrabPixelKind {
    Empty,
    Shell,
    ShellLines,
    Highlight,
    Crab,
    Claw,
    Eyes,
    Pupils,
    Sleep,
    Sweat,
    Food,
    Barnacles,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct Sprite {
    pub width: u32,
    pub height: u32,
    pub pixels: Vec<CrabPixelKind>,
}
