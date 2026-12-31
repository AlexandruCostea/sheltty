use crate::api::parse_command;
use crate::models::command::Command;

#[test]
fn parse_command_delegates() {
    assert_eq!(parse_command(":crab".to_string()), Some(Command::Crab));
    assert_eq!(parse_command("crab".to_string()), None);
}
