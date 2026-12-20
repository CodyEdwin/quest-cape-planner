package net.runelite.questcapeplanner.data;

import java.util.Collection;
import java.util.List;

/** Persistence boundary for per-character baselines. */
public interface CharacterStore {
    /** Loads stored characters; returns an empty list when nothing is stored or unreadable. */
    List<TrackedCharacter> load();

    /** Persists all characters. Returns {@code false} on failure instead of throwing. */
    boolean save(Collection<TrackedCharacter> characters);
}
