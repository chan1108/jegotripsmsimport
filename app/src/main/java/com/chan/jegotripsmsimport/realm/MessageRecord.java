package com.chan.jegotripsmsimport.realm;

public final class MessageRecord {
    public final long id;
    public final String messageId;
    public final String messageType;
    public final String text;
    public final String userId;
    public final String displayName;
    public final long time;
    public final boolean read;

    public MessageRecord(
            long id,
            String messageId,
            String messageType,
            String text,
            String userId,
            String displayName,
            long time,
            boolean read) {
        this.id = id;
        this.messageId = messageId;
        this.messageType = messageType;
        this.text = text;
        this.userId = userId;
        this.displayName = displayName;
        this.time = time;
        this.read = read;
    }
}
