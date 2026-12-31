const GIB: f64 = 1024.0 * 1024.0 * 1024.0;

pub fn format_as_gib(bytes: u64) -> String {
    format!("{:.1}", bytes as f64 / GIB)
}
