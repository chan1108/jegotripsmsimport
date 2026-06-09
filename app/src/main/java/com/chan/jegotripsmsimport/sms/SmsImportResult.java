package com.chan.jegotripsmsimport.sms;

public final class SmsImportResult {
    public final int imported;
    public final int skipped;
    public final int failed;

    public SmsImportResult(int imported, int skipped, int failed) {
        this.imported = imported;
        this.skipped = skipped;
        this.failed = failed;
    }

    public String summary() {
        return "已导入：" + imported + "，已跳过：" + skipped + "，失败：" + failed;
    }
}
