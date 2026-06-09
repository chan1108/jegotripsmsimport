package com.chan.jegotripsmsimport.sms;

import java.util.Objects;

final class SmsRowKey {
    private final String address;
    private final long date;
    private final String body;
    private final int type;

    private SmsRowKey(String address, long date, String body, int type) {
        this.address = SmsAddressNormalizer.normalize(address);
        this.date = date;
        this.body = normalizeBody(body);
        this.type = type;
    }

    static SmsRowKey from(SmsRow row) {
        return new SmsRowKey(row.address, row.date, row.body, row.type);
    }

    static SmsRowKey from(String address, long date, String body, int type) {
        return new SmsRowKey(address, date, body, type);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SmsRowKey)) {
            return false;
        }
        SmsRowKey that = (SmsRowKey) other;
        return date == that.date
                && type == that.type
                && Objects.equals(address, that.address)
                && Objects.equals(body, that.body);
    }

    @Override
    public int hashCode() {
        return Objects.hash(address, date, body, type);
    }

    private static String normalizeBody(String value) {
        if (value == null) {
            return null;
        }
        String normalizedNewlines = value.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder builder = new StringBuilder(normalizedNewlines.length());
        for (int offset = 0; offset < normalizedNewlines.length(); ) {
            int codePoint = normalizedNewlines.codePointAt(offset);
            if (shouldKeepBodyCodePoint(codePoint)) {
                builder.appendCodePoint(codePoint);
            }
            offset += Character.charCount(codePoint);
        }
        return builder.toString().trim();
    }

    private static boolean shouldKeepBodyCodePoint(int codePoint) {
        int type = Character.getType(codePoint);
        if (type == Character.FORMAT) {
            return false;
        }
        return !Character.isISOControl(codePoint) || codePoint == '\n' || codePoint == '\t';
    }
}
