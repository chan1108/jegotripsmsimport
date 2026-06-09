package com.chan.jegotripsmsimport.sms;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SmsDatabaseCleanerTest {
    @Test
    public void clearsSmsRowsWithExplicitNonEmptySelection() {
        RecordingDeleteOperation operation = new RecordingDeleteOperation(5730);

        int deleted = new SmsDatabaseCleaner().clear(operation);

        assertEquals(5730, deleted);
        assertEquals("_id IS NOT NULL", operation.selection);
        assertArrayEquals(new String[0], operation.selectionArgs);
    }

    private static final class RecordingDeleteOperation implements SmsDatabaseCleaner.DeleteOperation {
        private final int deleted;
        private String selection;
        private String[] selectionArgs;

        RecordingDeleteOperation(int deleted) {
            this.deleted = deleted;
        }

        @Override
        public int delete(String selection, String[] selectionArgs) {
            this.selection = selection;
            this.selectionArgs = selectionArgs;
            return deleted;
        }
    }
}
