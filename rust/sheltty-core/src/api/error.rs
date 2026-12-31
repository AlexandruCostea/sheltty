use crate::models::config::ConfigIssue;
use crate::models::list::ListIssue;

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum CoreError {
    #[error("invalid theme: {reason}")]
    InvalidTheme { reason: String },
    #[error("invalid sprite: {reason}")]
    InvalidSprite { reason: String },
    #[error("invalid config at line {line}: {reason}")]
    InvalidConfig { line: u32, reason: String },
    #[error("invalid list at line {line}: {reason}")]
    InvalidList { line: u32, reason: String },
}

impl From<ConfigIssue> for CoreError {
    fn from(issue: ConfigIssue) -> Self {
        Self::InvalidConfig {
            line: issue.line,
            reason: issue.reason,
        }
    }
}

impl From<ListIssue> for CoreError {
    fn from(issue: ListIssue) -> Self {
        Self::InvalidList {
            line: issue.line,
            reason: issue.reason,
        }
    }
}
