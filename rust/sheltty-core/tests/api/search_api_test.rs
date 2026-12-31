use crate::api::search_apps_and_commands;
use crate::models::search::{SearchEntry, SearchEntryKind};

fn app(id: &str, label: &str) -> SearchEntry {
    SearchEntry {
        id: id.to_string(),
        label: label.to_string(),
        kind: SearchEntryKind::App,
        launch_count: 0,
        last_launched_ms: 0,
    }
}

#[test]
fn search_ranks_apps_and_commands_together() {
    let shortcut = SearchEntry {
        id: "sc/1".to_string(),
        label: "crab-run".to_string(),
        kind: SearchEntryKind::Shortcut,
        launch_count: 0,
        last_launched_ms: 0,
    };
    let r = search_apps_and_commands(
        vec![app("a", "Crabby"), app("b", "Maps"), shortcut],
        vec!["crab".to_string()],
        "crab".to_string(),
        10,
    );
    assert_eq!(r.entries.len(), 2);
    assert_eq!(r.entries[0].id, "sc/1");
    assert_eq!(r.entries[0].kind, SearchEntryKind::Shortcut);
    assert_eq!(r.entries[0].matched_char_indices, vec![0, 1, 2, 3]);
    assert_eq!(r.entries[1].id, "a");
    assert_eq!(r.entries[1].kind, SearchEntryKind::App);
    assert_eq!(r.entries[1].matched_char_indices, vec![0, 1, 2, 3]);
    assert_eq!(r.commands[0].name_without_colon, "crab");
}

#[test]
fn search_passes_the_limit_through() {
    let r = search_apps_and_commands(vec![app("a", "Maps")], vec![], "maps".to_string(), 0);
    assert!(r.entries.is_empty());
}
