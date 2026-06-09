package com.chan.jegotripsmsimport.sms;

import java.util.List;

public final class SmsPreview {
    public final int total;
    public final int importable;
    public final int skipped;
    public final String text;
    public final List<Item> items;

    public SmsPreview(int total, int importable, int skipped, String text, List<Item> items) {
        this.total = total;
        this.importable = importable;
        this.skipped = skipped;
        this.text = text;
        this.items = items;
    }

    public static final class Item {
        public final int index;
        public final String address;
        public final String displayName;
        public final String body;
        public final String formattedTime;
        public final boolean read;
        public final boolean importable;

        public Item(
                int index,
                String address,
                String displayName,
                String body,
                String formattedTime,
                boolean read,
                boolean importable) {
            this.index = index;
            this.address = address;
            this.displayName = displayName;
            this.body = body;
            this.formattedTime = formattedTime;
            this.read = read;
            this.importable = importable;
        }
    }
}
