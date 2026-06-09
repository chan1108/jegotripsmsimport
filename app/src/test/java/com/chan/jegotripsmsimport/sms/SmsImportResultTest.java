package com.chan.jegotripsmsimport.sms;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SmsImportResultTest {
    @Test
    public void summarizesImportResultInChinese() {
        SmsImportResult result = new SmsImportResult(12, 3, 1);

        assertEquals("已导入：12，已跳过：3，失败：1", result.summary());
    }
}
