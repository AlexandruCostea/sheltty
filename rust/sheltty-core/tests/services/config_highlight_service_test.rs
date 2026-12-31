use crate::models::config_highlight::ConfigHighlightKind;
use crate::services::config_highlight_service::highlight_config;

/// One text per line, such as `Key(rows) = Number(3)`. Punctuation stands alone.
fn describe_highlights(source: &str) -> Vec<String> {
    source
        .lines()
        .zip(highlight_config(source))
        .map(|(line, highlighted)| {
            let describe_span = |start: u32, end: u32, kind| {
                let length = (end - start) as usize;
                let text: String = line.chars().skip(start as usize).take(length).collect();
                match kind {
                    ConfigHighlightKind::Punctuation => text,
                    _ => format!("{kind:?}({text})"),
                }
            };
            let spans = highlighted.spans.iter();
            spans
                .map(|span| describe_span(span.start, span.end, span.kind))
                .collect::<Vec<_>>()
                .join(" ")
        })
        .collect()
}

#[test]
fn every_kind_of_toml_text_is_highlighted() {
    let source = r##"# top comment

[status_bar] # header comment
keep_system_bar = true
name = "a\"=b"
[[widget]]
stats = ["os", 'battery'] # both
"##;
    assert_eq!(
        describe_highlights(source),
        [
            "Comment(# top comment)",
            "",
            "Table([status_bar]) Comment(# header comment)",
            "Key(keep_system_bar) = Number(true)",
            r#"Key(name) = Text("a\"=b")"#,
            "Table([[widget]])",
            r#"Key(stats) = [ Text("os") , Text('battery') ] Comment(# both)"#,
        ]
    );
}

#[test]
fn keys_and_values_are_told_apart_in_inline_tables_and_long_lists() {
    let source = r##"home.crab = false
home = { user = "alex", rows = 3.5 }
home = { stats = ["os", "battery"], crab = true }
"quoted" = 'val'
stats = [
  "a=b",
  'c=d', # note = 1
]
"##;
    assert_eq!(
        describe_highlights(source),
        [
            "Key(home) . Key(crab) = Number(false)",
            r#"Key(home) = { Key(user) = Text("alex") , Key(rows) = Number(3.5) }"#,
            r#"Key(home) = { Key(stats) = [ Text("os") , Text("battery") ] , Key(crab) = Number(true) }"#,
            r#"Key("quoted") = Text('val')"#,
            "Key(stats) = [",
            r#"Text("a=b") ,"#,
            "Text('c=d') , Comment(# note = 1)",
            "]",
        ]
    );
}

#[test]
fn broken_lines_are_still_highlighted() {
    let source = r#"bare_err
unterminated = "abc
'abc
"def\
"#;
    assert_eq!(
        describe_highlights(source),
        [
            "Text(bare_err)",
            r#"Key(unterminated) = Text("abc)"#,
            "Text('abc)",
            r#"Text("def\)"#,
        ]
    );
}

#[test]
fn unknown_keys_are_marked_once_the_file_is_valid() {
    let unknown = |source: &str| -> Vec<u32> {
        let lines = highlight_config(source).into_iter();
        lines
            .filter(|line| line.unknown)
            .map(|line| line.number)
            .collect()
    };
    assert_eq!(
        unknown("[status_bar]\nkeep_system_bar = true\nblur = 4\n"),
        [3]
    );
    assert!(unknown("[status_bar]\nblur = 4\nbroken =\n").is_empty());
}
