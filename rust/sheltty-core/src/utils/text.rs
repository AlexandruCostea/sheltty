pub fn line_number_at_byte(source: &str, byte_offset: usize) -> u32 {
    let end = byte_offset.min(source.len());
    let newlines = source.as_bytes()[..end]
        .iter()
        .filter(|&&b| b == b'\n')
        .count();
    u32::try_from(newlines).map_or(u32::MAX, |n| n.saturating_add(1))
}
