pub mod api;
pub mod models;
pub mod services;
pub mod utils;
pub mod validators;

uniffi::setup_scaffolding!();

#[cfg(test)]
#[path = "../tests/mod.rs"]
mod tests;
