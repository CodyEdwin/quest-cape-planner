package net.runelite.questcapeplanner.data;

/** Persistence boundary for profiles and the active selection. */
public interface ProfileStore {
    /** Loads stored data; returns {@link StoreData#empty()} when nothing is stored or unreadable. */
    StoreData load();

    /** Persists a full snapshot. Returns {@code false} on failure instead of throwing. */
    boolean save(StoreData data);
}
