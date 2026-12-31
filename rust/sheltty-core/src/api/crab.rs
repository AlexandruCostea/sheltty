use crate::api::CoreError;
use crate::models::crab::{CrabState, CrabStateInput, Sprite};
use crate::services::{crab_sprite_service, crab_state_service};

#[uniffi::export]
pub fn choose_crab_state(input: CrabStateInput) -> CrabState {
    crab_state_service::choose_crab_state(&input)
}

#[uniffi::export]
pub fn stack_layers_into_sprite(layers: Vec<String>) -> Result<Sprite, CoreError> {
    crab_sprite_service::stack_layers_into_sprite(&layers)
        .map_err(|reason| CoreError::InvalidSprite { reason })
}

#[uniffi::export]
pub fn stack_layer_sets_into_sprites(sets: Vec<Vec<String>>) -> Result<Vec<Sprite>, CoreError> {
    crab_sprite_service::stack_layer_sets_into_sprites(&sets)
        .map_err(|reason| CoreError::InvalidSprite { reason })
}
