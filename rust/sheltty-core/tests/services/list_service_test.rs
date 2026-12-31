use crate::services::list_service::{
    add_list_item, parse_list_items, remove_done_list_items, swap_list_lines, toggle_list_item_done,
};

#[test]
fn open_items_keep_their_order_and_done_ones_go_last() {
    let list = parse_list_items("- first\nx done one\n- second\nx done two\n- last\n");
    assert_eq!(
        list.iter()
            .map(|i| (i.line, i.done, i.text.as_str()))
            .collect::<Vec<_>>(),
        [
            (1, false, "first"),
            (3, false, "second"),
            (5, false, "last"),
            (2, true, "done one"),
            (4, true, "done two"),
        ]
    );
}

#[test]
fn typed_text_is_never_a_command() {
    for text in [
        "x ray appointment",
        "- dash",
        "(A) call",
        "2026-12-16 +home @phone due:12-18 pri:A",
    ] {
        let open = add_list_item("", text);
        assert_eq!(parse_list_items(&open)[0].text, text);
        assert!(!parse_list_items(&open)[0].done);

        let done = toggle_list_item_done(&open, 1).unwrap();
        assert_eq!(parse_list_items(&done)[0].text, text);
        assert!(parse_list_items(&done)[0].done);
        assert_eq!(toggle_list_item_done(&done, 1).unwrap(), open);
    }
}

#[test]
fn add_appends_one_line_and_skips_blank_text() {
    assert_eq!(add_list_item("- a\n", "   "), "- a\n");
    assert_eq!(
        add_list_item("", "first line\r\n  second line\n"),
        "- first line second line\n"
    );
    assert_eq!(add_list_item("- a\n", "b"), "- a\n- b\n");
}

#[test]
fn toggle_changes_only_the_marker_of_its_line() {
    let open = "- a   b\n- call - bank\n- buy milk\n";
    let done = toggle_list_item_done(open, 2).unwrap();
    assert_eq!(done, "- a   b\nx call - bank\n- buy milk\n");
    assert_eq!(toggle_list_item_done(&done, 2).unwrap(), open);
}

#[test]
fn toggle_rejects_a_line_out_of_range() {
    assert_eq!(toggle_list_item_done("", 1).unwrap_err().line, 1);
    assert_eq!(toggle_list_item_done("- a\n", 0).unwrap_err().line, 0);
    assert_eq!(toggle_list_item_done("- a\n", 2).unwrap_err().line, 2);
}

#[test]
fn swap_exchanges_two_lines_and_rejects_a_line_out_of_range() {
    let source = "- a\nx b\n- c\n";
    assert_eq!(swap_list_lines(source, 1, 3).unwrap(), "- c\nx b\n- a\n");
    assert_eq!(swap_list_lines(source, 1, 1).unwrap(), source);
    assert_eq!(swap_list_lines(source, 0, 2).unwrap_err().line, 0);
    assert_eq!(swap_list_lines(source, 1, 4).unwrap_err().line, 4);
}

#[test]
fn clear_done_removes_only_done_lines() {
    let source = "- 2 oat milk\nx coffee beans\n- 6 eggs\nx apples\n";
    assert_eq!(remove_done_list_items(source), "- 2 oat milk\n- 6 eggs\n");
}
