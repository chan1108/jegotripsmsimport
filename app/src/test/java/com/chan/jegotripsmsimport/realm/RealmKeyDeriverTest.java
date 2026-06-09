package com.chan.jegotripsmsimport.realm;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class RealmKeyDeriverTest {
    @Test
    public void parsesUserIdFromEncryptedRealmFileName() {
        assertEquals("12345678", RealmKeyDeriver.userIdFromFileName("encrypted_12345678.realm"));
    }

    @Test
    public void rejectsUnexpectedFileName() {
        try {
            RealmKeyDeriver.userIdFromFileName("12345678.realm");
        } catch (IllegalArgumentException expected) {
            assertEquals("Realm 文件名必须是 encrypted_<用户ID>.realm", expected.getMessage());
            return;
        }
        throw new AssertionError("Expected IllegalArgumentException");
    }

    @Test
    public void derivesJegoTripRealmKeyForKnownUser() {
        byte[] actual = RealmKeyDeriver.deriveKey("12345678");
        String expectedAscii = "12345678@android12345678@android12345678@android12345678@android";
        assertEquals(64, actual.length);
        assertArrayEquals(expectedAscii.getBytes(StandardCharsets.UTF_8), actual);
        assertEquals(
                "313233343536373840616e64726f6964313233343536373840616e64726f6964313233343536373840616e64726f6964313233343536373840616e64726f6964",
                RealmKeyDeriver.toHex(actual));
    }
}
