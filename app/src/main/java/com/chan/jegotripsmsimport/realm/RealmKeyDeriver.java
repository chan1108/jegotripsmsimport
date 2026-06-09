package com.chan.jegotripsmsimport.realm;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class RealmKeyDeriver {
    private static final String PREFIX = "encrypted_";
    private static final String SUFFIX = ".realm";
    private static final String KEY_SUFFIX = "@android-dev-key";

    private RealmKeyDeriver() {
    }

    public static String userIdFromFileName(String fileName) {
        if (fileName == null || !fileName.startsWith(PREFIX) || !fileName.endsWith(SUFFIX)) {
            throw new IllegalArgumentException("Realm 文件名必须是 encrypted_<用户ID>.realm");
        }
        String userId = fileName.substring(PREFIX.length(), fileName.length() - SUFFIX.length());
        if (userId.isEmpty()) {
            throw new IllegalArgumentException("Realm 文件名必须是 encrypted_<用户ID>.realm");
        }
        return userId;
    }

    public static byte[] deriveKey(String userId) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException("用户 ID 不能为空");
        }
        String shortKey = userId + KEY_SUFFIX;
        if (shortKey.length() > 16) {
            shortKey = shortKey.substring(0, 16);
        }
        StringBuilder builder = new StringBuilder(64);
        for (int i = 0; i < 4; i++) {
            builder.append(shortKey);
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format(Locale.US, "%02x", value & 0xff));
        }
        return builder.toString();
    }
}
