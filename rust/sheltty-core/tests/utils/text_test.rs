use crate::utils::text::line_number_at_byte;

#[test]
fn counts_lines_from_one() {
    let s = "a\nbb\nccc";
    assert_eq!(line_number_at_byte(s, 0), 1);
    assert_eq!(line_number_at_byte(s, 1), 1);
    assert_eq!(line_number_at_byte(s, 2), 2);
    assert_eq!(line_number_at_byte(s, 5), 3);
}

#[test]
fn offset_past_the_end_is_the_last_line() {
    assert_eq!(line_number_at_byte("a\nb", 99), 2);
    assert_eq!(line_number_at_byte("", 3), 1);
}
