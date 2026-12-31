use crate::api::{
    CoreError, add_list_item, parse_list_items, remove_done_list_items, swap_list_lines,
    toggle_list_item_done,
};

#[test]
fn list_exports_delegate_and_map_errors() {
    let s = add_list_item(String::new(), "buy milk".to_string());
    let s = add_list_item(s, "2 oat milk".to_string());
    let list = parse_list_items(s.clone());
    assert_eq!(list.len(), 2);

    let swapped = swap_list_lines(s, 1, 2).unwrap();
    assert_eq!(
        parse_list_items(swapped.clone())
            .iter()
            .map(|i| i.text.as_str())
            .collect::<Vec<_>>(),
        vec!["2 oat milk", "buy milk"]
    );

    let done = toggle_list_item_done(swapped, 1).unwrap();
    let ticked = parse_list_items(done.clone());
    assert_eq!(ticked.len(), 2);
    assert!(!ticked[0].done);
    assert!(ticked[1].done);
    assert_eq!(remove_done_list_items(done), "- buy milk\n");

    let err = toggle_list_item_done(String::new(), 1).unwrap_err();
    let CoreError::InvalidList { line, .. } = &err else {
        panic!("wrong variant: {err:?}");
    };
    assert_eq!(*line, 1);
    assert!(err.to_string().contains("invalid list at line 1"));

    let swap_err = swap_list_lines("a\n".to_string(), 1, 5).unwrap_err();
    assert!(matches!(swap_err, CoreError::InvalidList { line: 5, .. }));
}
