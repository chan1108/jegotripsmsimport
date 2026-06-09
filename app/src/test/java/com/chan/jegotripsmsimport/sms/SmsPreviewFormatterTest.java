package com.chan.jegotripsmsimport.sms;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class SmsPreviewFormatterTest {
    @Test
    public void formatsStatsAndCapsPreviewAtFiftyRows() {
        List<MessageRecord> records = new ArrayList<>();
        for (int i = 1; i <= 55; i++) {
            records.add(new MessageRecord(
                    i,
                    "mid-" + i,
                    null,
                    "body " + i,
                    "1008" + i,
                    "Name " + i,
                    1710000000000L + i,
                    i % 2 == 0));
        }

        SmsPreview preview = new SmsPreviewFormatter().format(records, 50);

        assertTrue(preview.text.contains("已解密总数：55"));
        assertTrue(preview.text.contains("可导入：55"));
        assertTrue(preview.text.contains("已跳过：0"));
        assertTrue(preview.text.contains("1. 10081"));
        assertTrue(preview.text.contains("body 50"));
        assertFalse(preview.text.contains("body 51"));
        assertTrue(preview.text.contains("仅显示前 50 条，共 55 条。"));
    }

    @Test
    public void countsSkippedRowsAcrossAllRecords() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(new MessageRecord(1, "mid-1", null, "body", "10086", null, 1710000000000L, true));
        records.add(new MessageRecord(2, "mid-2", null, "", "10086", null, 1710000000001L, true));
        records.add(new MessageRecord(3, "mid-3", null, "body", "", null, 1710000000002L, true));
        records.add(new MessageRecord(4, "mid-4", null, "body", "10086", null, 0L, true));

        SmsPreview preview = new SmsPreviewFormatter().format(records, 50);

        assertTrue(preview.text.contains("已解密总数：4"));
        assertTrue(preview.text.contains("可导入：1"));
        assertTrue(preview.text.contains("已跳过：3"));
    }

    @Test
    public void exposesStructuredPreviewItemsForCardRendering() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(new MessageRecord(1, "mid-1", null, "hello world", "10086", "Service", 1710000000000L, true));
        records.add(new MessageRecord(2, "mid-2", null, "", "10010", null, 1710000000001L, false));

        SmsPreview preview = new SmsPreviewFormatter().format(records, 1);

        assertEquals(1, preview.items.size());
        SmsPreview.Item item = preview.items.get(0);
        assertEquals(1, item.index);
        assertEquals("+8610086", item.address);
        assertEquals("Service", item.displayName);
        assertEquals("hello world", item.body);
        assertEquals(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                .format(new Date(1710000000000L)), item.formattedTime);
        assertTrue(item.read);
        assertTrue(item.importable);
    }

    @Test
    public void previewShowsNormalizedImportAddressWhenItDiffersFromOriginalAddress() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(new MessageRecord(1, "mid-1", null, "body", "+95588", "Bank", 1710000000000L, true));
        records.add(new MessageRecord(2, "mid-2", null, "body", "+85212345678", "HK", 1710000000001L, true));

        SmsPreview preview = new SmsPreviewFormatter().format(records, 50);

        assertTrue(preview.text.contains("1. +95588 -> +8695588"));
        assertTrue(preview.text.contains("2. +85212345678"));
        assertFalse(preview.text.contains("+85212345678 ->"));
        assertEquals("+8695588", preview.items.get(0).address);
        assertEquals("+85212345678", preview.items.get(1).address);
    }
}
