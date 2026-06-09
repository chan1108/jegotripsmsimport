package com.chan.jegotripsmsimport.sms;

import static org.junit.Assert.assertEquals;

import android.provider.Telephony;
import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class SmsImportBatchPlannerTest {
    @Test
    public void createsContentValueBatchesAndCountsSkippedRows() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "body 1", "10086", 1710000000001L));
        records.add(record(2, "body 2", "+85212345678", 1710000000002L));
        records.add(record(3, "", "10010", 1710000000003L));
        records.add(record(4, "body 4", "1069095599", 1710000000004L));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 2);

        assertEquals(1, plan.skipped);
        assertEquals(2, plan.batches.size());
        assertEquals(2, plan.batches.get(0).length);
        assertEquals(1, plan.batches.get(1).length);

        SmsRow first = plan.batches.get(0)[0];
        assertEquals("+8610086", first.address);
        assertEquals("body 1", first.body);
        assertEquals(1710000000001L, first.date);
        assertEquals(Telephony.Sms.MESSAGE_TYPE_INBOX, first.type);

        SmsRow second = plan.batches.get(0)[1];
        assertEquals("+85212345678", second.address);

        SmsRow third = plan.batches.get(1)[0];
        assertEquals("+861069095599", third.address);
    }

    @Test
    public void skipsRowsThatAlreadyExistOrRepeatWithinTheSameImport() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "existing", "10086", 1710000000001L));
        records.add(record(2, "new", "10010", 1710000000002L));
        records.add(record(3, "new", "10010", 1710000000002L));

        Set<SmsRowKey> existing = new HashSet<>();
        existing.add(SmsRowKey.from(new SmsRow(
                "+8610086",
                "existing",
                1710000000001L,
                1,
                Telephony.Sms.MESSAGE_TYPE_INBOX)));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 10, existing);

        assertEquals(2, plan.skipped);
        assertEquals(1, plan.batches.size());
        assertEquals(1, plan.batches.get(0).length);
        assertEquals("+8610010", plan.batches.get(0)[0].address);
        assertEquals("new", plan.batches.get(0)[0].body);
    }

    @Test
    public void skipsRowsAlreadyImportedWithOlderAddressFormats() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "mobile body", "13162431524", 1729400981850L));
        records.add(record(2, "service body", "1069095599", 1729400981851L));

        Set<SmsRowKey> existing = new HashSet<>();
        existing.add(SmsRowKey.from(
                "13162431524",
                1729400981850L,
                "mobile body",
                Telephony.Sms.MESSAGE_TYPE_INBOX));
        existing.add(SmsRowKey.from(
                "+1069095599",
                1729400981851L,
                "service body",
                Telephony.Sms.MESSAGE_TYPE_INBOX));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 10, existing);

        assertEquals(2, plan.skipped);
        assertEquals(0, plan.batches.size());
    }

    @Test
    public void skipsRowsAlreadyImportedWithMinorBodyFormattingDifferences() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "line 1\nline 2", "10086", 1729400981850L));

        Set<SmsRowKey> existing = new HashSet<>();
        existing.add(SmsRowKey.from(
                "+8610086",
                1729400981850L,
                " line 1\r\nline 2 ",
                Telephony.Sms.MESSAGE_TYPE_INBOX));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 10, existing);

        assertEquals(1, plan.skipped);
        assertEquals(0, plan.batches.size());
    }

    @Test
    public void skipsRowsAlreadyImportedWithInvisibleBodyCharacters() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "visible provider body", "13162431524", 1729400981850L));

        Set<SmsRowKey> existing = new HashSet<>();
        existing.add(SmsRowKey.from(
                "+8613162431524",
                1729400981850L,
                "\uFEFFvisible\u200B provider\u200C body\u0000",
                Telephony.Sms.MESSAGE_TYPE_INBOX));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 10, existing);

        assertEquals(1, plan.skipped);
        assertEquals(0, plan.batches.size());
    }

    @Test
    public void keepsRowsWithSameAddressTimestampAndTypeWhenVisibleBodiesDiffer() {
        List<MessageRecord> records = new ArrayList<>();
        records.add(record(1, "second visible body", "13162431524", 1729400981850L));

        Set<SmsRowKey> existing = new HashSet<>();
        existing.add(SmsRowKey.from(
                "+8613162431524",
                1729400981850L,
                "first visible body",
                Telephony.Sms.MESSAGE_TYPE_INBOX));

        SmsImportPlan plan = new SmsImportBatchPlanner(new SmsRowMapper()).plan(records, 10, existing);

        assertEquals(0, plan.skipped);
        assertEquals(1, plan.batches.size());
        assertEquals(1, plan.batches.get(0).length);
        assertEquals("second visible body", plan.batches.get(0)[0].body);
    }

    private static MessageRecord record(long id, String body, String address, long time) {
        return new MessageRecord(id, "mid-" + id, null, body, address, null, time, true);
    }
}
