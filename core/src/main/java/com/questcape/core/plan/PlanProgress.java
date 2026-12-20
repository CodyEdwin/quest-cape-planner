package com.questcape.core.plan;

/** Progress helpers shared by the plan screen and profile summaries. */
public final class PlanProgress {
    private PlanProgress() {
    }

    /**
     * XP-based plan progress from the profile's baseline XP remaining to now.
     * A profile created with every target already met starts at 100%.
     */
    public static double xpProgress(long baselineXpRemaining, long currentXpRemaining) {
        if (baselineXpRemaining <= 0L) {
            return currentXpRemaining <= 0L ? 1.0 : 0.0;
        }
        double raw = (double) (baselineXpRemaining - currentXpRemaining) / (double) baselineXpRemaining;
        if (raw < 0.0) {
            return 0.0;
        }
        if (raw > 1.0) {
            return 1.0;
        }
        return raw;
    }

    public static int xpPercent(long baselineXpRemaining, long currentXpRemaining) {
        return (int) Math.round(xpProgress(baselineXpRemaining, currentXpRemaining) * 100.0);
    }
}
