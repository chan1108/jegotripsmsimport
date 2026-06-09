package com.chan.jegotripsmsimport.sms;

public final class SmsRow {
    public final String address;
    public final String body;
    public final long date;
    public final int read;
    public final int type;

    public SmsRow(String address, String body, long date, int read, int type) {
        this.address = address;
        this.body = body;
        this.date = date;
        this.read = read;
        this.type = type;
    }
}
