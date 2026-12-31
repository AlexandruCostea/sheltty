use crate::models::command::Command;

pub fn parse_command(line: &str) -> Option<Command> {
    let name = line.trim().strip_prefix(':')?;
    Some(match name.to_lowercase().as_str() {
        "crab" => Command::Crab,
        "theme" => Command::Theme,
        "widgets" => Command::Widgets,
        "settings" => Command::Settings,
        "config" => Command::Config,
        "reload" => Command::Reload,
        "shortcuts" => Command::Shortcuts,
        "about" => Command::About,
        "privacy" => Command::Privacy,
        _ => Command::Unknown {
            name: name.to_string(),
        },
    })
}
