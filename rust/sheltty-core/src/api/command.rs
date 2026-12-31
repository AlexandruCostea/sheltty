use crate::models::command::Command;
use crate::services::command_service;

#[uniffi::export]
pub fn parse_command(line: String) -> Option<Command> {
    command_service::parse_command(&line)
}
