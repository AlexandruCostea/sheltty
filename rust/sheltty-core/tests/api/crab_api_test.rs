use crate::api::{
    CoreError, choose_crab_state, stack_layer_sets_into_sprites, stack_layers_into_sprite,
};
use crate::models::crab::{CrabMood, CrabPixelKind, CrabState, CrabStateInput};

#[test]
fn choose_crab_state_delegates() {
    let state = choose_crab_state(CrabStateInput {
        hour: 12,
        dnd: false,
        online: true,
        battery_temp_tenths_c: 300,
        battery_percent: 80,
        charging: true,
        uptime_ms: 0,
    });
    assert_eq!(
        state,
        CrabState {
            mood: CrabMood::Eating,
            barnacles: false
        }
    );
}

#[test]
fn stack_layers_into_sprite_returns_the_sprite() {
    let sprite = stack_layers_into_sprite(vec!["s.".to_string(), ".r".to_string()]).unwrap();
    assert_eq!(sprite.pixels[0], CrabPixelKind::Shell);
    assert_eq!(sprite.pixels[1], CrabPixelKind::Crab);
}

#[test]
fn stack_layers_into_sprite_maps_the_reason_into_invalid_sprite() {
    let err = stack_layers_into_sprite(Vec::new()).unwrap_err();
    let CoreError::InvalidSprite { reason } = &err else {
        panic!("wrong variant: {err:?}");
    };
    assert_eq!(reason, "no layers");
    assert_eq!(err.to_string(), "invalid sprite: no layers");
}

#[test]
fn stack_layer_sets_into_sprites_returns_one_sprite_per_set() {
    let sprites =
        stack_layer_sets_into_sprites(vec![vec!["s".to_string()], vec!["r".to_string()]]).unwrap();
    assert_eq!(sprites.len(), 2);
    assert_eq!(sprites[1].pixels[0], CrabPixelKind::Crab);
}

#[test]
fn stack_layer_sets_into_sprites_names_the_failing_set() {
    let err = stack_layer_sets_into_sprites(vec![vec!["s".to_string()], Vec::new()]).unwrap_err();
    assert_eq!(err.to_string(), "invalid sprite: set 1: no layers");
}
