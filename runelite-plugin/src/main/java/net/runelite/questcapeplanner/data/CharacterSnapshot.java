package net.runelite.questcapeplanner.data;

import com.questcape.core.model.PlayerStats;

import java.util.Objects;

/**
 * One live reading of the logged-in character: display name, current real skill
 * levels/XP and quest points, read from RuneLite's Client on the client thread.
 */
public final class CharacterSnapshot {
    private final String name;
    private final PlayerStats stats;
    private final int questPoints;

    public CharacterSnapshot(String name, PlayerStats stats, int questPoints) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be empty");
        }
        if (stats == null) {
            throw new IllegalArgumentException("stats must not be null");
        }
        this.name = name.trim();
        this.stats = stats;
        this.questPoints = Math.max(0, questPoints);
    }

    public String name() {
        return name;
    }

    public PlayerStats stats() {
        return stats;
    }

    public int questPoints() {
        return questPoints;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CharacterSnapshot)) {
            return false;
        }
        CharacterSnapshot that = (CharacterSnapshot) o;
        return questPoints == that.questPoints && name.equals(that.name) && stats.equals(that.stats);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, stats, questPoints);
    }
}
