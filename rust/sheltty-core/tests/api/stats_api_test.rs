use crate::api::format_stats;
use crate::models::widget::StatKey;

use crate::tests::common::input;

#[test]
fn format_stats_delegates() {
    let v = format_stats(input(), vec![StatKey::Os, StatKey::Apps]);
    assert_eq!(v.header, "pixel 9");
    assert_eq!(v.lines[0].value, "Android 16 (API 36)");
    assert_eq!(v.lines[1].label, "apps");
}
