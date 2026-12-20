package net.runelite.questcapeplanner.data;

import com.questcape.core.model.PlayerStats;

/** Fetches a character's current Old School RuneScape highscores. */
public interface HiscoresClient {
    PlayerStats fetch(String username) throws HiscoresLookupException;
}
