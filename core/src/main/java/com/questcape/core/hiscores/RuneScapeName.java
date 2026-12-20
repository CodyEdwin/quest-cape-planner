package com.questcape.core.hiscores;

/**
 * Normalisation and validation for RuneScape display names entered in the app.
 * Official names are 1-12 characters using letters, numbers, spaces and underscores.
 */
public final class RuneScapeName {
    public static final int MAX_LENGTH = 12;

    private RuneScapeName() {
    }

    /** Trims the input and collapses internal runs of whitespace into single spaces. */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", " ");
    }

    public static boolean isValid(String normalized) {
        if (normalized == null || normalized.isEmpty() || normalized.length() > MAX_LENGTH) {
            return false;
        }
        if (!normalized.equals(normalized.trim())) {
            return false;
        }
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == ' '
                    || c == '_';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }
}
