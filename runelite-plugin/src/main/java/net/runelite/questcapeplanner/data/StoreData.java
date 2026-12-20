package net.runelite.questcapeplanner.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Serialized snapshot of all profiles plus the active selection. */
public final class StoreData {
    private final List<Profile> profiles;
    private final String activeProfileId;

    public StoreData(List<Profile> profiles, String activeProfileId) {
        this.profiles = Collections.unmodifiableList(new ArrayList<>(profiles));
        this.activeProfileId = activeProfileId;
    }

    public static StoreData empty() {
        return new StoreData(Collections.emptyList(), null);
    }

    public List<Profile> profiles() {
        return profiles;
    }

    public String activeProfileId() {
        return activeProfileId;
    }
}
