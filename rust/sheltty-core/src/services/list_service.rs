use crate::models::list::{ListIssue, ListItem};

const OPEN_PREFIX: &str = "- ";
const DONE_PREFIX: &str = "x ";

fn parse_item(line: u32, content: &str) -> Option<ListItem> {
    let (done, text) = match content.strip_prefix(DONE_PREFIX) {
        Some(text) => (true, text),
        None => (false, content.strip_prefix(OPEN_PREFIX)?),
    };
    Some(ListItem {
        line,
        done,
        text: text.to_string(),
    })
}

pub fn parse_list_items(source: &str) -> Vec<ListItem> {
    let mut items: Vec<ListItem> = (1..)
        .zip(source.lines())
        .filter_map(|(line, content)| parse_item(line, content))
        .collect();
    items.sort_by_key(|item| (item.done, item.line));
    items
}

pub fn add_list_item(source: &str, text: &str) -> String {
    let single_line = text
        .lines()
        .map(str::trim)
        .filter(|part| !part.is_empty())
        .collect::<Vec<_>>()
        .join(" ");
    if single_line.is_empty() {
        return source.to_string();
    }
    format!("{source}{OPEN_PREFIX}{single_line}\n")
}

fn index_of_line(lines: &[&str], line: u32) -> Result<usize, ListIssue> {
    (line as usize)
        .checked_sub(1)
        .filter(|&index| index < lines.len())
        .ok_or_else(|| ListIssue {
            line,
            reason: format!("line {line} out of range (len {})", lines.len()),
        })
}

fn join_lines(lines: &[&str]) -> String {
    lines.iter().flat_map(|line| [*line, "\n"]).collect()
}

pub fn toggle_list_item_done(source: &str, line: u32) -> Result<String, ListIssue> {
    let mut lines: Vec<&str> = source.lines().collect();
    let index = index_of_line(&lines, line)?;
    let toggled = match lines[index].strip_prefix(DONE_PREFIX) {
        Some(text) => format!("{OPEN_PREFIX}{text}"),
        None => lines[index].replacen(OPEN_PREFIX, DONE_PREFIX, 1),
    };
    lines[index] = &toggled;
    Ok(join_lines(&lines))
}

pub fn swap_list_lines(
    source: &str,
    first_line: u32,
    second_line: u32,
) -> Result<String, ListIssue> {
    let mut lines: Vec<&str> = source.lines().collect();
    let first = index_of_line(&lines, first_line)?;
    let second = index_of_line(&lines, second_line)?;
    lines.swap(first, second);
    Ok(join_lines(&lines))
}

pub fn remove_done_list_items(source: &str) -> String {
    let open_lines: Vec<&str> = source
        .lines()
        .filter(|line| !line.starts_with(DONE_PREFIX))
        .collect();
    join_lines(&open_lines)
}
