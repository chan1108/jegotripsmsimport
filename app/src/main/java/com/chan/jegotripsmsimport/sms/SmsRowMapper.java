package com.chan.jegotripsmsimport.sms;

import android.provider.Telephony;
import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.Optional;

public final class SmsRowMapper {
    public Optional<SmsRow> map(MessageRecord record) {
        String body = trimToNull(record.text);
        String address = SmsAddressNormalizer.normalize(record.userId);
        if (body == null || address == null || record.time <= 0L) {
            return Optional.empty();
        }
        return Optional.of(new SmsRow(
                address,
                body,
                record.time,
                record.read ? 1 : 0,
                Telephony.Sms.MESSAGE_TYPE_INBOX));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
