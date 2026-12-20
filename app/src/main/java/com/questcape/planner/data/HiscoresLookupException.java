package com.questcape.planner.data;

import com.questcape.core.hiscores.RuneScapeName;

/**
 * Small domain-specific error with a user-presentable message. Lives in the app
 * data layer so UI code can show {@link #getMessage()} directly.
 */
public final class HiscoresLookupException extends Exception {
    public enum Reason {
        NOT_FOUND,
        REJECTED,
        NETWORK,
        SERVER,
        INVALID_RESPONSE
    }

    private final Reason reason;

    public HiscoresLookupException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public HiscoresLookupException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public static HiscoresLookupException invalidName() {
        return new HiscoresLookupException(Reason.REJECTED,
                "Enter a valid RuneScape name: 1-12 letters, numbers, spaces or underscores.");
    }

    public static HiscoresLookupException notFound(String username) {
        return new HiscoresLookupException(Reason.NOT_FOUND,
                "No OSRS account named \"" + RuneScapeName.normalize(username)
                        + "\" was found on the highscores.");
    }
}
