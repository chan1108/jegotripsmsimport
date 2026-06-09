package com.chan.jegotripsmsimport.realm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RealmFileSelectionTest {
    @Test
    public void acceptsEncryptedRealmFileNameAndExposesUserId() {
        RealmFileSelection selection = RealmFileSelection.fromDisplayName("encrypted_12345678.realm");

        assertTrue(selection.valid);
        assertEquals("12345678", selection.userId);
        assertEquals("encrypted_12345678.realm", selection.displayName);
    }

    @Test
    public void rejectsInvalidRealmFileNameBeforeImportActions() {
        RealmFileSelection selection = RealmFileSelection.fromDisplayName("messages.realm");

        assertFalse(selection.valid);
        assertEquals("", selection.userId);
        assertEquals("Realm 文件名必须是 encrypted_<用户ID>.realm", selection.message);
    }
}
