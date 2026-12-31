use crate::models::crab::{CrabMood, CrabState, CrabStateInput};
use crate::services::crab_state_service::choose_crab_state;

const SEVEN_DAYS_MS: u64 = 7 * 24 * 60 * 60 * 1000;

fn input() -> CrabStateInput {
    CrabStateInput {
        hour: 12,
        dnd: false,
        online: true,
        battery_temp_tenths_c: 300,
        battery_percent: 80,
        charging: false,
        uptime_ms: 0,
    }
}

fn mood(i: CrabStateInput) -> CrabMood {
    choose_crab_state(&i).mood
}

#[test]
fn anything_else_is_idle_without_barnacles() {
    assert_eq!(
        choose_crab_state(&input()),
        CrabState {
            mood: CrabMood::Idle,
            barnacles: false
        }
    );
}

#[test]
fn night_is_asleep_from_23_to_0659() {
    for hour in [23, 0, 3, 6] {
        assert_eq!(
            mood(CrabStateInput { hour, ..input() }),
            CrabMood::Asleep,
            "{hour}"
        );
    }
    for hour in [7, 12, 22] {
        assert_eq!(
            mood(CrabStateInput { hour, ..input() }),
            CrabMood::Idle,
            "{hour}"
        );
    }
    let edge = CrabStateInput { hour: 6, ..input() };
    assert_eq!(mood(edge), CrabMood::Asleep);
}

#[test]
fn dnd_is_asleep_at_any_hour() {
    let i = CrabStateInput {
        dnd: true,
        ..input()
    };
    assert_eq!(mood(i), CrabMood::Asleep);
}

#[test]
fn offline_is_hiding() {
    let i = CrabStateInput {
        online: false,
        ..input()
    };
    assert_eq!(mood(i), CrabMood::Hiding);
}

#[test]
fn hot_is_over_40_degrees() {
    let at = |t| CrabStateInput {
        battery_temp_tenths_c: t,
        ..input()
    };
    assert_eq!(mood(at(400)), CrabMood::Idle);
    assert_eq!(mood(at(401)), CrabMood::Hot);
}

#[test]
fn tired_is_under_15_percent_and_not_charging() {
    let at = |p, charging| CrabStateInput {
        battery_percent: p,
        charging,
        ..input()
    };
    assert_eq!(mood(at(14, false)), CrabMood::Tired);
    assert_eq!(mood(at(15, false)), CrabMood::Idle);
    assert_eq!(mood(at(14, true)), CrabMood::Eating);
}

#[test]
fn charging_is_eating() {
    let i = CrabStateInput {
        charging: true,
        ..input()
    };
    assert_eq!(mood(i), CrabMood::Eating);
}

#[test]
fn moods_are_checked_top_to_bottom() {
    let all = CrabStateInput {
        hour: 2,
        dnd: true,
        online: false,
        battery_temp_tenths_c: 450,
        battery_percent: 5,
        ..input()
    };
    assert_eq!(mood(all), CrabMood::Asleep);
    let no_sleep = CrabStateInput {
        hour: 12,
        dnd: false,
        ..all
    };
    assert_eq!(mood(no_sleep), CrabMood::Hiding);
    let online = CrabStateInput {
        online: true,
        ..no_sleep
    };
    assert_eq!(mood(online), CrabMood::Hot);
    let cool = CrabStateInput {
        battery_temp_tenths_c: 300,
        ..online
    };
    assert_eq!(mood(cool), CrabMood::Tired);
    let charging = CrabStateInput {
        charging: true,
        ..cool
    };
    assert_eq!(mood(charging), CrabMood::Eating);
}

#[test]
fn barnacles_grow_at_seven_days_over_any_mood() {
    let day = input();
    let cases = [
        (CrabStateInput { dnd: true, ..day }, CrabMood::Asleep),
        (
            CrabStateInput {
                online: false,
                ..day
            },
            CrabMood::Hiding,
        ),
        (
            CrabStateInput {
                battery_temp_tenths_c: 401,
                ..day
            },
            CrabMood::Hot,
        ),
        (
            CrabStateInput {
                battery_percent: 14,
                ..day
            },
            CrabMood::Tired,
        ),
        (
            CrabStateInput {
                charging: true,
                ..day
            },
            CrabMood::Eating,
        ),
        (day, CrabMood::Idle),
    ];
    for (i, mood) in cases {
        for (uptime_ms, barnacles) in [(SEVEN_DAYS_MS - 1, false), (SEVEN_DAYS_MS, true)] {
            assert_eq!(
                choose_crab_state(&CrabStateInput { uptime_ms, ..i }),
                CrabState { mood, barnacles },
                "{uptime_ms}"
            );
        }
    }
}
