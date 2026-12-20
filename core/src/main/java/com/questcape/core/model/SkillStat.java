package com.questcape.core.model;

import java.util.Objects;

/**
 * One skill row from the highscores: rank on the leaderboard (-1 when unranked),
 * current level and total experience.
 */
public final class SkillStat {
    public static final int UNRANKED = -1;
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 126;

    private final int rank;
    private final int level;
    private final long xp;

    public SkillStat(int rank, int level, long xp) {
        if (level < 0 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Invalid skill level: " + level);
        }
        if (xp < 0) {
            throw new IllegalArgumentException("Invalid skill xp: " + xp);
        }
        this.rank = rank;
        this.level = level;
        this.xp = xp;
    }

    public int rank() {
        return rank;
    }

    public int level() {
        return level;
    }

    public long xp() {
        return xp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SkillStat)) {
            return false;
        }
        SkillStat that = (SkillStat) o;
        return rank == that.rank && level == that.level && xp == that.xp;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rank, level, xp);
    }

    @Override
    public String toString() {
        return "SkillStat{rank=" + rank + ", level=" + level + ", xp=" + xp + '}';
    }
}
