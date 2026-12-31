use crate::models::crab::{CrabMood, CrabState, CrabStateInput};

const SEVEN_DAYS_MS: u64 = 7 * 24 * 60 * 60 * 1000;

pub fn choose_crab_state(input: &CrabStateInput) -> CrabState {
    let night = input.hour >= 23 || input.hour < 7;
    let mood = if night || input.dnd {
        CrabMood::Asleep
    } else if !input.online {
        CrabMood::Hiding
    } else if input.battery_temp_tenths_c > 400 {
        CrabMood::Hot
    } else if input.battery_percent < 15 && !input.charging {
        CrabMood::Tired
    } else if input.charging {
        CrabMood::Eating
    } else {
        CrabMood::Idle
    };
    CrabState {
        mood,
        barnacles: input.uptime_ms >= SEVEN_DAYS_MS,
    }
}
