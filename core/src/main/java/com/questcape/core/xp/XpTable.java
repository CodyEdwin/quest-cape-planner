package com.questcape.core.xp;

/**
 * Canonical OSRS experience table for levels 1..126.
 *
 * <p>XP(L) = floor( (1/4) * sum_{n=1}^{L-1} floor(n + 300 * 2^(n/7)) )</p>
 */
public final class XpTable {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 126;

    private static final long[] XP_BY_LEVEL = new long[MAX_LEVEL + 1];

    static {
        long points = 0;
        for (int level = 1; level <= MAX_LEVEL; level++) {
            XP_BY_LEVEL[level] = points / 4;
            points += (long) Math.floor(level + 300.0 * Math.pow(2.0, level / 7.0));
        }
    }

    private XpTable() {
    }

    /**
     * Experience required to reach {@code level}. Level 0 maps to 0 XP so callers can
     * treat "no progress" uniformly.
     */
    public static long xpForLevel(int level) {
        if (level <= 0) {
            return 0L;
        }
        if (level > MAX_LEVEL) {
            throw new IllegalArgumentException("Level out of range: " + level);
        }
        return XP_BY_LEVEL[level];
    }

    /** Experience needed to go from {@code fromLevel} to {@code toLevel}, never negative. */
    public static long xpBetween(int fromLevel, int toLevel) {
        if (toLevel <= fromLevel) {
            return 0L;
        }
        return xpForLevel(toLevel) - xpForLevel(fromLevel);
    }
}
