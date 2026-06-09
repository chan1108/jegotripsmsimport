package com.chan.jegotripsmsimport.sms;

public final class SmsAddressNormalizer {
    private SmsAddressNormalizer() {
    }

    public static String normalize(String address) {
        String trimmed = trimToNull(address);
        if (trimmed == null) {
            return trimmed;
        }
        if (!trimmed.startsWith("+")) {
            return isDigitsOnly(trimmed) ? "+86" + trimmed : trimmed;
        }
        String digits = trimmed.substring(1);
        if (digits.startsWith("852")) {
            return trimmed;
        }
        if (digits.startsWith("86")) {
            return trimmed;
        }
        if (isMainlandServiceNumber(digits)) {
            return "+86" + digits;
        }
        return trimmed;
    }

    public static String displayMapping(String original, String normalized) {
        String originalValue = trimToNull(original);
        String normalizedValue = trimToNull(normalized);
        if (originalValue == null) {
            return "-";
        }
        if (normalizedValue == null || originalValue.equals(normalizedValue)) {
            return originalValue;
        }
        return originalValue + " -> " + normalizedValue;
    }

    private static boolean isMainlandServiceNumber(String digits) {
        return digits.startsWith("10")
                || digits.startsWith("95")
                || digits.startsWith("96")
                || digits.startsWith("106")
                || digits.startsWith("125");
    }

    private static boolean isDigitsOnly(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
