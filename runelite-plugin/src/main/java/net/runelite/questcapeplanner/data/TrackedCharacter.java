package net.runelite.questcapeplanner.data;

import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Saved starting point for one RuneScape character, created automatically the first
 * time the character is seen. Holds the baseline levels/XP snapshot; every level gained
 * after this baseline counts toward Quest Cape progress.
 */
public final class TrackedCharacter {
    private final String name;
    private final long firstSeenAtMillis;
    private final long lastSeenAtMillis;
    private final Map<Skill, Integer> baselineLevels;
    private final Map<Skill, Long> baselineXp;

    public TrackedCharacter(String name, long firstSeenAtMillis, long lastSeenAtMillis,
                            Map<Skill, Integer> baselineLevels, Map<Skill, Long> baselineXp) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be empty");
        }
        if (baselineLevels == null || baselineXp == null) {
            throw new IllegalArgumentException("baseline maps must not be null");
        }
        EnumMap<Skill, Integer> levels = new EnumMap<>(Skill.class);
        EnumMap<Skill, Long> xp = new EnumMap<>(Skill.class);
        for (Skill skill : Skill.values()) {
            Integer level = baselineLevels.get(skill);
            Long skillXp = baselineXp.get(skill);
            if (level == null || level < 1 || level > 126) {
                throw new IllegalArgumentException("Invalid baseline level for " + skill + ": " + level);
            }
            if (skillXp == null || skillXp < 0L) {
                throw new IllegalArgumentException("Invalid baseline XP for " + skill + ": " + skillXp);
            }
            levels.put(skill, level);
            xp.put(skill, skillXp);
        }
        this.name = name.trim();
        this.firstSeenAtMillis = Math.max(0L, firstSeenAtMillis);
        this.lastSeenAtMillis = Math.max(this.firstSeenAtMillis, lastSeenAtMillis);
        this.baselineLevels = Collections.unmodifiableMap(levels);
        this.baselineXp = Collections.unmodifiableMap(xp);
    }

    /** Creates a baseline from the first snapshot seen for this character. */
    public static TrackedCharacter start(String name, PlayerStats stats, long nowMillis) {
        if (stats == null) {
            throw new IllegalArgumentException("stats must not be null");
        }
        EnumMap<Skill, Integer> levels = new EnumMap<>(Skill.class);
        EnumMap<Skill, Long> xp = new EnumMap<>(Skill.class);
        for (Skill skill : Skill.values()) {
            levels.put(skill, stats.level(skill));
            xp.put(skill, stats.xp(skill));
        }
        return new TrackedCharacter(name, nowMillis, nowMillis, levels, xp);
    }

    /** Copy with updated display name casing and last-seen timestamp. */
    public TrackedCharacter seen(String displayName, long nowMillis) {
        return new TrackedCharacter(displayName, firstSeenAtMillis, nowMillis, baselineLevels, baselineXp);
    }

    public String name() {
        return name;
    }

    public long firstSeenAtMillis() {
        return firstSeenAtMillis;
    }

    public long lastSeenAtMillis() {
        return lastSeenAtMillis;
    }

    public Map<Skill, Integer> baselineLevels() {
        return baselineLevels;
    }

    public Map<Skill, Long> baselineXp() {
        return baselineXp;
    }

    public int baselineLevel(Skill skill) {
        return baselineLevels.get(skill);
    }

    public long baselineXp(Skill skill) {
        return baselineXp.get(skill);
    }

    public int baselineTotalLevel() {
        int total = 0;
        for (int level : baselineLevels.values()) {
            total += level;
        }
        return total;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TrackedCharacter)) {
            return false;
        }
        TrackedCharacter that = (TrackedCharacter) o;
        return firstSeenAtMillis == that.firstSeenAtMillis
                && lastSeenAtMillis == that.lastSeenAtMillis
                && name.equals(that.name)
                && baselineLevels.equals(that.baselineLevels)
                && baselineXp.equals(that.baselineXp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, firstSeenAtMillis, lastSeenAtMillis, baselineLevels, baselineXp);
    }

    @Override
    public String toString() {
        return "TrackedCharacter{" + name + ", baselineTotal=" + baselineTotalLevel()
                + ", firstSeen=" + firstSeenAtMillis + '}';
    }
}
