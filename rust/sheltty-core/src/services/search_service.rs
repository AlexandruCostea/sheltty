use std::cmp::{Ordering, Reverse};
use std::collections::HashSet;

use nucleo_matcher::pattern::{AtomKind, CaseMatching, Normalization, Pattern};
use nucleo_matcher::{Config, Matcher, Utf32Str};

use crate::models::search::{
    MatchedCommand, MatchedEntry, SearchEntry, SearchEntryKind, SearchResults,
};

/// About one matched letter in nucleo's scoring (its per-char match score is 16).
const MAX_LAUNCH_BONUS: f64 = 16.0;
const LAUNCHES_FOR_MAX_BONUS: f64 = 32.0;

pub fn launch_count_bonus(count: u32) -> u32 {
    let scaled = MAX_LAUNCH_BONUS * f64::from(count).ln_1p() / LAUNCHES_FOR_MAX_BONUS.ln_1p();
    scaled.min(MAX_LAUNCH_BONUS) as u32
}

struct TextMatch {
    score: u32,
    indices: Vec<u32>,
}

struct Scorer {
    matcher: Matcher,
    pattern: Pattern,
    buf: Vec<char>,
}

impl Scorer {
    fn new(query: &str) -> Self {
        Self {
            matcher: Matcher::new(Config::DEFAULT),
            pattern: Pattern::new(
                query,
                CaseMatching::Ignore,
                Normalization::Smart,
                AtomKind::Fuzzy,
            ),
            buf: Vec::new(),
        }
    }

    fn score_text(&mut self, text: &str) -> Option<TextMatch> {
        let haystack = Utf32Str::new(text, &mut self.buf);
        let mut indices = Vec::new();
        let score = self
            .pattern
            .indices(haystack, &mut self.matcher, &mut indices)?;
        indices.sort_unstable();
        indices.dedup();
        Some(TextMatch { score, indices })
    }
}

fn without_duplicate_ids(entries: &[SearchEntry]) -> Vec<&SearchEntry> {
    let mut seen_ids = HashSet::new();
    entries
        .iter()
        .filter(|entry| seen_ids.insert(entry.id.as_str()))
        .collect()
}

pub fn search_apps_and_commands(
    entries: &[SearchEntry],
    commands: &[String],
    query: &str,
    max_entries: u32,
) -> SearchResults {
    let max_entries = usize::try_from(max_entries).unwrap_or(usize::MAX);
    let entries = without_duplicate_ids(entries);
    let query = query.trim();
    if query.is_empty() {
        return SearchResults {
            recent_entries: recently_launched(&entries, max_entries),
            entries: apps_sorted_by_label(&entries),
            commands: rank_commands(commands, ""),
        };
    }
    match query.strip_prefix(':') {
        Some(rest) => SearchResults {
            recent_entries: Vec::new(),
            entries: Vec::new(),
            commands: rank_commands(commands, rest.trim()),
        },
        None => SearchResults {
            recent_entries: Vec::new(),
            entries: rank_entries(&entries, query, max_entries),
            commands: rank_commands(commands, query),
        },
    }
}

fn compare_labels_ignoring_case(a: &str, b: &str) -> Ordering {
    a.to_lowercase()
        .cmp(&b.to_lowercase())
        .then_with(|| a.cmp(b))
}

fn recently_launched(entries: &[&SearchEntry], max_entries: usize) -> Vec<MatchedEntry> {
    let mut recent: Vec<&SearchEntry> = entries
        .iter()
        .copied()
        .filter(|entry| entry.last_launched_ms > 0)
        .collect();
    recent.sort_by(|a, b| {
        b.last_launched_ms
            .cmp(&a.last_launched_ms)
            .then_with(|| compare_labels_ignoring_case(&a.label, &b.label))
    });
    recent
        .into_iter()
        .take(max_entries)
        .map(|entry| to_matched_entry(entry, Vec::new()))
        .collect()
}

fn apps_sorted_by_label(entries: &[&SearchEntry]) -> Vec<MatchedEntry> {
    let mut all: Vec<&SearchEntry> = entries
        .iter()
        .copied()
        .filter(|entry| entry.kind == SearchEntryKind::App)
        .collect();
    all.sort_by(|a, b| compare_labels_ignoring_case(&a.label, &b.label));
    all.into_iter()
        .map(|entry| to_matched_entry(entry, Vec::new()))
        .collect()
}

fn to_matched_entry(entry: &SearchEntry, matched_char_indices: Vec<u32>) -> MatchedEntry {
    MatchedEntry {
        id: entry.id.clone(),
        label: entry.label.clone(),
        kind: entry.kind,
        matched_char_indices,
    }
}

fn rank_entries(entries: &[&SearchEntry], query: &str, max_entries: usize) -> Vec<MatchedEntry> {
    let mut scorer = Scorer::new(query);
    let mut hits: Vec<(u32, &SearchEntry, Vec<u32>)> = entries
        .iter()
        .filter_map(|&entry| {
            let hit = scorer.score_text(&entry.label)?;
            Some((
                hit.score + launch_count_bonus(entry.launch_count),
                entry,
                hit.indices,
            ))
        })
        .collect();
    hits.sort_by(|a, b| {
        Reverse(a.0)
            .cmp(&Reverse(b.0))
            .then_with(|| compare_labels_ignoring_case(&a.1.label, &b.1.label))
    });
    hits.into_iter()
        .take(max_entries)
        .map(|(_, entry, matched_char_indices)| to_matched_entry(entry, matched_char_indices))
        .collect()
}

fn rank_commands(commands: &[String], query: &str) -> Vec<MatchedCommand> {
    let mut scorer = Scorer::new(query);
    let mut hits: Vec<(u32, &String, Vec<u32>)> = commands
        .iter()
        .filter_map(|name| {
            let hit = scorer.score_text(name)?;
            Some((hit.score, name, hit.indices))
        })
        .collect();
    hits.sort_by(|a, b| Reverse(a.0).cmp(&Reverse(b.0)).then_with(|| a.1.cmp(b.1)));
    hits.into_iter()
        .map(|(_, name, matched_char_indices)| MatchedCommand {
            name_without_colon: name.clone(),
            matched_char_indices,
        })
        .collect()
}
