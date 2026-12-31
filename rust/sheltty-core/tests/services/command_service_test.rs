use crate::models::command::Command;
use crate::services::command_service::parse_command;

fn unknown(name: &str) -> Option<Command> {
    Some(Command::Unknown {
        name: name.to_string(),
    })
}

#[test]
fn lines_without_a_colon_are_not_commands() {
    assert_eq!(parse_command("firefox"), None);
    assert_eq!(parse_command(""), None);
    assert_eq!(parse_command("a :crab"), None);
}

#[test]
fn plain_commands_ignore_case_and_outer_space() {
    assert_eq!(parse_command(":theme"), Some(Command::Theme));
    assert_eq!(parse_command(":config"), Some(Command::Config));
    assert_eq!(parse_command(":crab"), Some(Command::Crab));
    assert_eq!(parse_command("  :CRAB  "), Some(Command::Crab));
    assert_eq!(parse_command(":widgets"), Some(Command::Widgets));
    assert_eq!(parse_command(":settings"), Some(Command::Settings));
    assert_eq!(parse_command(":reload"), Some(Command::Reload));
    assert_eq!(parse_command(":shortcuts"), Some(Command::Shortcuts));
    assert_eq!(parse_command(":about"), Some(Command::About));
    assert_eq!(parse_command(" :Privacy "), Some(Command::Privacy));
    assert_eq!(parse_command(":notifs"), unknown("notifs"));
}

#[test]
fn text_after_a_command_makes_it_unknown() {
    assert_eq!(parse_command(":theme gruvbox"), unknown("theme gruvbox"));
    assert_eq!(parse_command(":config export"), unknown("config export"));
}

#[test]
fn other_names_are_unknown() {
    assert_eq!(parse_command(":x"), unknown("x"));
    assert_eq!(parse_command(":"), unknown(""));
    assert_eq!(parse_command(":Nope"), unknown("Nope"));
}
