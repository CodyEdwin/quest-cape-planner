package com.questcape.core.hiscores;

/** Thrown when the highscores lite feed is not in the expected format. */
public class HiscoresFormatException extends Exception {
    public HiscoresFormatException(String message) {
        super(message);
    }

    public HiscoresFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
