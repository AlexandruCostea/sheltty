mod command;
mod config;
mod crab;
mod error;
mod list;
mod search;
mod stats;
mod theme;

pub use command::parse_command;
pub use config::{
    add_missing_widget_keys, add_widget, highlight_config, move_widget, parse_config,
    remove_widget, set_config_value, update_widget,
};
pub use crab::{choose_crab_state, stack_layer_sets_into_sprites, stack_layers_into_sprite};
pub use error::CoreError;
pub use list::{
    add_list_item, parse_list_items, remove_done_list_items, swap_list_lines, toggle_list_item_done,
};
pub use search::search_apps_and_commands;
pub use stats::format_stats;
pub use theme::parse_theme;
