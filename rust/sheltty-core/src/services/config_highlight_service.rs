use std::collections::HashSet;

use crate::models::config_highlight::{
    ConfigHighlightKind, ConfigHighlightSpan, HighlightedConfigLine,
};
use crate::services::config_service;

fn has_equals_outside_quotes(chars: &[char]) -> bool {
    let mut i = 0;
    while i < chars.len() {
        match chars[i] {
            '#' => return false,
            '=' => return true,
            quote @ ('"' | '\'') => i = end_of_string(chars, i, quote),
            _ => i += 1,
        }
    }
    false
}

fn end_of_string(chars: &[char], start: usize, quote: char) -> usize {
    let mut i = start + 1;
    while i < chars.len() {
        if quote == '"' && chars[i] == '\\' {
            i = (i + 2).min(chars.len());
        } else if chars[i] == quote {
            return i + 1;
        } else {
            i += 1;
        }
    }
    i
}

fn is_number_or_bool(word: &str) -> bool {
    word == "true"
        || word == "false"
        || word
            .as_bytes()
            .first()
            .is_some_and(|b| b.is_ascii_digit() || *b == b'+' || *b == b'-')
}

fn highlight_span(start: usize, end: usize, kind: ConfigHighlightKind) -> ConfigHighlightSpan {
    ConfigHighlightSpan {
        start: start as u32,
        end: end as u32,
        kind,
    }
}

fn highlight_table_header(chars: &[char], start: usize) -> Vec<ConfigHighlightSpan> {
    let len = chars.len();
    let mut comment_start = start;
    while comment_start < len && chars[comment_start] != '#' {
        comment_start += 1;
    }
    let mut header_end = comment_start;
    while chars[header_end - 1].is_whitespace() {
        header_end -= 1;
    }
    let mut spans = vec![highlight_span(
        start,
        header_end,
        ConfigHighlightKind::Table,
    )];
    if comment_start < len {
        spans.push(highlight_span(
            comment_start,
            len,
            ConfigHighlightKind::Comment,
        ));
    }
    spans
}

fn highlight_line(line: &str) -> Vec<ConfigHighlightSpan> {
    let chars: Vec<char> = line.chars().collect();
    let len = chars.len();
    let mut spans = Vec::new();
    let mut i = 0;

    while i < len && chars[i].is_whitespace() {
        i += 1;
    }

    if chars.get(i) == Some(&'[') {
        return highlight_table_header(&chars, i);
    }

    let mut expect_key = has_equals_outside_quotes(&chars);
    let mut delimiters: Vec<char> = Vec::new();

    while i < len {
        let ch = chars[i];
        if ch.is_whitespace() {
            i += 1;
            continue;
        }
        if ch == '#' {
            spans.push(highlight_span(i, len, ConfigHighlightKind::Comment));
            break;
        }
        if ch == '"' || ch == '\'' {
            let end = end_of_string(&chars, i, ch);
            let kind = if expect_key {
                ConfigHighlightKind::Key
            } else {
                ConfigHighlightKind::Text
            };
            spans.push(highlight_span(i, end, kind));
            i = end;
            continue;
        }
        if matches!(ch, '=' | '[' | ']' | '{' | '}' | ',') || (expect_key && ch == '.') {
            spans.push(highlight_span(i, i + 1, ConfigHighlightKind::Punctuation));
            match ch {
                '=' => expect_key = false,
                '{' => {
                    delimiters.push('{');
                    expect_key = true;
                }
                '[' => {
                    delimiters.push('[');
                }
                '}' | ']' => {
                    delimiters.pop();
                }
                ',' if delimiters.last() == Some(&'{') => expect_key = true,
                _ => {}
            }
            i += 1;
            continue;
        }

        let start = i;
        while i < len {
            let c = chars[i];
            if c.is_whitespace()
                || matches!(c, '#' | '=' | '[' | ']' | '{' | '}' | ',' | '"' | '\'')
                || (expect_key && c == '.')
            {
                break;
            }
            i += 1;
        }
        let word: String = chars[start..i].iter().collect();
        let kind = if expect_key {
            ConfigHighlightKind::Key
        } else if is_number_or_bool(&word) {
            ConfigHighlightKind::Number
        } else {
            ConfigHighlightKind::Text
        };
        spans.push(highlight_span(start, i, kind));
    }

    spans
}

pub fn highlight_config(source: &str) -> Vec<HighlightedConfigLine> {
    let unknown_lines: HashSet<u32> = config_service::parse_config(source)
        .map(|c| c.unknown_keys.into_iter().map(|u| u.line).collect())
        .unwrap_or_default();

    source
        .lines()
        .enumerate()
        .map(|(idx, line)| {
            let number = (idx + 1) as u32;
            HighlightedConfigLine {
                number,
                spans: highlight_line(line),
                unknown: unknown_lines.contains(&number),
            }
        })
        .collect()
}
