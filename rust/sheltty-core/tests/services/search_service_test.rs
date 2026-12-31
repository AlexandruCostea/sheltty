use crate::models::search::{MatchedEntry, SearchEntry, SearchEntryKind};
use crate::services::search_service::{launch_count_bonus, search_apps_and_commands};

fn app(id: &str, label: &str, count: u32, last: u64) -> SearchEntry {
    SearchEntry {
        id: id.to_string(),
        label: label.to_string(),
        kind: SearchEntryKind::App,
        launch_count: count,
        last_launched_ms: last,
    }
}

fn shortcut(id: &str, label: &str, count: u32, last: u64) -> SearchEntry {
    SearchEntry {
        kind: SearchEntryKind::Shortcut,
        ..app(id, label, count, last)
    }
}

fn plain(id: &str, label: &str) -> SearchEntry {
    app(id, label, 0, 0)
}

fn cmds(names: &[&str]) -> Vec<String> {
    names.iter().map(|s| s.to_string()).collect()
}

fn ids(apps: &[MatchedEntry]) -> Vec<&str> {
    apps.iter().map(|a| a.id.as_str()).collect()
}

#[test]
fn empty_query_lists_recents_newest_first() {
    let apps = [
        app("old", "Old", 1, 100),
        app("never", "Never", 5, 0),
        app("new", "New", 1, 300),
        app("mid", "Mid", 1, 200),
    ];
    let r = search_apps_and_commands(&apps, &[], "", 2);
    assert_eq!(ids(&r.recent_entries), ["new", "mid"]);
    assert!(
        r.recent_entries
            .iter()
            .all(|a| a.matched_char_indices.is_empty())
    );
}

#[test]
fn empty_query_lists_every_app_by_label_and_every_command_after_the_recents() {
    let entries = [
        plain("z", "zoo"),
        app("m", "Mail", 1, 100),
        shortcut("sc", "claude", 1, 200),
        plain("a", "Alpha"),
    ];
    let r = search_apps_and_commands(&entries, &cmds(&["widgets", "crab"]), "", 1);
    assert_eq!(ids(&r.recent_entries), ["sc"]);
    assert_eq!(ids(&r.entries), ["a", "m", "z"]);
    let names: Vec<_> = r
        .commands
        .iter()
        .map(|c| c.name_without_colon.as_str())
        .collect();
    assert_eq!(names, ["crab", "widgets"]);
}

#[test]
fn whitespace_query_counts_as_empty() {
    let apps = [app("a", "A", 1, 5)];
    assert_eq!(
        ids(&search_apps_and_commands(&apps, &[], "  \t ", 8).recent_entries),
        ["a"]
    );
}

#[test]
fn recents_break_time_ties_by_label() {
    let apps = [app("b", "Beta", 0, 7), app("a", "Alpha", 0, 7)];
    let r = search_apps_and_commands(&apps, &[], "", 8);
    assert_eq!(ids(&r.recent_entries), ["a", "b"]);
}

#[test]
fn matching_is_case_insensitive() {
    let r = search_apps_and_commands(&[plain("a", "Firefox")], &[], "FIRE", 8);
    assert_eq!(r.entries[0].matched_char_indices, vec![0, 1, 2, 3]);
    let r = search_apps_and_commands(&[plain("a", "firefox")], &[], "Fire", 8);
    assert_eq!(ids(&r.entries), ["a"]);
}

#[test]
fn matched_char_indices_count_chars_for_non_ascii_labels() {
    let r = search_apps_and_commands(&[plain("a", "Ünïcode café")], &[], "cafe", 8);
    assert_eq!(r.entries[0].matched_char_indices, vec![8, 9, 10, 11]);
    let r = search_apps_and_commands(&[plain("a", "日本語 Maps")], &[], "maps", 8);
    assert_eq!(r.entries[0].matched_char_indices, vec![4, 5, 6, 7]);
}

#[test]
fn matched_char_indices_are_sorted_and_unique() {
    let r = search_apps_and_commands(&[plain("a", "Signal Messenger")], &[], "sig mes", 8);
    let m = &r.entries[0].matched_char_indices;
    assert!(!m.is_empty());
    assert!(m.windows(2).all(|w| w[0] < w[1]));
}

#[test]
fn launch_bonus_breaks_a_tie() {
    let apps = [app("a", "Maps", 0, 0), app("b", "Maps", 10, 0)];
    assert_eq!(
        ids(&search_apps_and_commands(&apps, &[], "maps", 8).entries),
        ["b", "a"]
    );
}

#[test]
fn equal_scores_go_by_label() {
    let apps = [plain("b", "Zeta"), plain("a", "Zeta"), plain("c", "Zeta")];
    let r = search_apps_and_commands(&apps, &[], "zeta", 8);
    assert_eq!(ids(&r.entries), ["b", "a", "c"]);
    let apps = [plain("1", "Mapz"), plain("2", "Mapy")];
    let r = search_apps_and_commands(&apps, &[], "map", 8);
    assert_eq!(ids(&r.entries), ["2", "1"]);
}

#[test]
fn label_tie_break_ignores_case_then_falls_back_to_exact_label() {
    let apps = [plain("1", "zeta"), plain("2", "Beta"), plain("3", "Zeta")];
    let r = search_apps_and_commands(&apps, &[], "eta", 8);
    assert_eq!(ids(&r.entries), ["2", "3", "1"]);
    let apps = [
        app("lower", "alpha", 0, 5),
        app("upper", "Alpha", 0, 5),
        app("beta", "beta", 0, 5),
    ];
    assert_eq!(
        ids(&search_apps_and_commands(&apps, &[], "", 8).recent_entries),
        ["upper", "lower", "beta"]
    );
}

#[test]
fn launch_bonus_does_not_beat_a_clearly_better_match() {
    let apps = [
        app("scattered", "Cool Hat Rain Ocean Mail Eggs", 100_000, 0),
        app("exact", "Chrome", 0, 0),
    ];
    assert_eq!(
        ids(&search_apps_and_commands(&apps, &[], "chrome", 8).entries)[0],
        "exact"
    );
}

#[test]
fn launch_bonus_grows_with_count_and_saturates() {
    assert_eq!(launch_count_bonus(0), 0);
    assert!(launch_count_bonus(1) > 0);
    assert!(launch_count_bonus(5) > launch_count_bonus(1));
    assert_eq!(launch_count_bonus(32), 16);
    assert_eq!(launch_count_bonus(u32::MAX), 16);
}

#[test]
fn limit_caps_apps_but_not_commands() {
    let apps = [
        plain("1", "Map one"),
        plain("2", "Map two"),
        plain("3", "Map three"),
    ];
    let commands = cmds(&["map", "maps", "mapping"]);
    let r = search_apps_and_commands(&apps, &commands, "map", 2);
    assert_eq!(r.entries.len(), 2);
    assert_eq!(r.commands.len(), 3);
}

#[test]
fn query_without_colon_matches_apps_and_commands() {
    let r = search_apps_and_commands(
        &[plain("a", "Crabby")],
        &cmds(&["crab", "widgets"]),
        "crab",
        8,
    );
    assert_eq!(ids(&r.entries), ["a"]);
    assert_eq!(r.commands.len(), 1);
    assert_eq!(r.commands[0].name_without_colon, "crab");
    assert_eq!(r.commands[0].matched_char_indices, vec![0, 1, 2, 3]);
}

#[test]
fn leading_colon_matches_commands_only() {
    let r = search_apps_and_commands(
        &[plain("a", "Crabby")],
        &cmds(&["crab", "widgets"]),
        ":cra",
        8,
    );
    assert!(r.entries.is_empty());
    assert_eq!(r.commands[0].name_without_colon, "crab");
    assert_eq!(r.commands[0].matched_char_indices, vec![0, 1, 2]);
}

#[test]
fn lone_colon_lists_every_command_by_name() {
    let r = search_apps_and_commands(&[plain("a", "A")], &cmds(&["widgets", "crab"]), ":", 8);
    assert!(r.entries.is_empty());
    let names: Vec<_> = r
        .commands
        .iter()
        .map(|c| c.name_without_colon.as_str())
        .collect();
    assert_eq!(names, ["crab", "widgets"]);
    assert!(r.commands.iter().all(|c| c.matched_char_indices.is_empty()));
}

#[test]
fn no_match_gives_empty_results() {
    let r = search_apps_and_commands(&[plain("a", "Maps")], &cmds(&["crab"]), "zzzz", 8);
    assert!(r.entries.is_empty());
    assert!(r.commands.is_empty());
}

#[test]
fn an_id_appears_once_even_across_kinds() {
    let entries = [
        app("same", "Claude", 1, 10),
        shortcut("same", "Claude", 5, 20),
    ];
    let ranked = search_apps_and_commands(&entries, &[], "claude", 8);
    assert_eq!(ranked.entries.len(), 1);
    assert_eq!(ranked.entries[0].kind, SearchEntryKind::App);

    let blank = search_apps_and_commands(&entries, &[], "", 8);
    assert_eq!(blank.recent_entries.len(), 1);
    assert_eq!(blank.recent_entries[0].kind, SearchEntryKind::App);
}

#[test]
fn only_an_empty_query_has_a_recent_part() {
    let apps = [app("a", "Maps", 1, 5)];
    for (query, recents) in [("", 1), ("maps", 0), (":", 0)] {
        let r = search_apps_and_commands(&apps, &[], query, 8);
        assert_eq!(r.recent_entries.len(), recents, "{query}");
    }
}

#[test]
fn commands_rank_by_score_then_name() {
    let names = |commands: &[&str], query: &str| -> Vec<String> {
        let r = search_apps_and_commands(&[], &cmds(commands), query, 8);
        let found = r.commands.into_iter();
        found.map(|c| c.name_without_colon).collect()
    };
    assert_eq!(names(&["settings", "theme"], "t"), ["theme", "settings"]);
    assert_eq!(names(&["crab", "config"], "c"), ["config", "crab"]);
}
