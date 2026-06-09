package com.chan.jegotripsmsimport.sms;

import android.content.ContentResolver;
import android.provider.Telephony;

public final class SmsDatabaseCleaner {
    private static final String DELETE_ALL_SMS_SELECTION = "_id IS NOT NULL";
    private static final String[] EMPTY_SELECTION_ARGS = new String[0];

    public int clear(ContentResolver resolver) {
        return clear((selection, selectionArgs) ->
                resolver.delete(Telephony.Sms.CONTENT_URI, selection, selectionArgs));
    }

    int clear(DeleteOperation operation) {
        return operation.delete(DELETE_ALL_SMS_SELECTION, EMPTY_SELECTION_ARGS);
    }

    interface DeleteOperation {
        int delete(String selection, String[] selectionArgs);
    }
}
