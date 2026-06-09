package com.chan.jegotripsmsimport.sms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.provider.Telephony;
import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.Optional;
import org.junit.Test;

public class SmsRowMapperTest {
    @Test
    public void mapsIncomingMessageLogRecordToSmsRow() {
        MessageRecord record = new MessageRecord(
                7L, "mid-1", "incoming", "hello", "13800138000", "Alice", 1710000000000L, true);

        Optional<SmsRow> row = new SmsRowMapper().map(record);

        assertTrue(row.isPresent());
        assertEquals("+8613800138000", row.get().address);
        assertEquals("hello", row.get().body);
        assertEquals(1710000000000L, row.get().date);
        assertEquals(1, row.get().read);
        assertEquals(Telephony.Sms.MESSAGE_TYPE_INBOX, row.get().type);
    }

    @Test
    public void alwaysMapsJegoTripBackedUpMessagesToInbox() {
        String[] messageTypes = {"out", "sent", "SEND", "message_outgoing", "incoming", null};
        SmsRowMapper mapper = new SmsRowMapper();

        for (String messageType : messageTypes) {
            Optional<SmsRow> row = mapper.map(new MessageRecord(
                    1L, "mid", messageType, "body", "10086", null, 1710000000000L, false));
            assertTrue("Expected row for " + messageType, row.isPresent());
            assertEquals(Telephony.Sms.MESSAGE_TYPE_INBOX, row.get().type);
        }
    }

    @Test
    public void normalizesImportedSmsAddressesWithoutBreakingHongKongNumbers() {
        SmsRowMapper mapper = new SmsRowMapper();

        assertEquals("+8695588", mapAddress(mapper, "+95588"));
        assertEquals("+861069095599", mapAddress(mapper, "+1069095599"));
        assertEquals("+8610086", mapAddress(mapper, "+10086"));
        assertEquals("+8613800138000", mapAddress(mapper, "+8613800138000"));
        assertEquals("+8613800138000", mapAddress(mapper, "13800138000"));
        assertEquals("+8610096", mapAddress(mapper, "10096"));
        assertEquals("+861069095599", mapAddress(mapper, "1069095599"));
        assertEquals("+85212345678", mapAddress(mapper, "+85212345678"));
        assertEquals("+441234567890", mapAddress(mapper, "+441234567890"));
    }

    @Test
    public void skipsRecordsMissingRequiredSmsFields() {
        SmsRowMapper mapper = new SmsRowMapper();

        assertFalse(mapper.map(new MessageRecord(1L, "mid", "in", "", "10086", null, 1L, true)).isPresent());
        assertFalse(mapper.map(new MessageRecord(1L, "mid", "in", "body", "", null, 1L, true)).isPresent());
        assertFalse(mapper.map(new MessageRecord(1L, "mid", "in", "body", "10086", null, 0L, true)).isPresent());
    }

    private static String mapAddress(SmsRowMapper mapper, String address) {
        Optional<SmsRow> row = mapper.map(new MessageRecord(
                1L, "mid", "in", "body", address, null, 1710000000000L, true));
        assertTrue(row.isPresent());
        return row.get().address;
    }
}
