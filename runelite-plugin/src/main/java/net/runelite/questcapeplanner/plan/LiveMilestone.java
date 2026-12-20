package net.runelite.questcapeplanner.plan;

import java.util.Objects;

/**
 * One level-up step in a live skill checklist, measured from the character's baseline
 * level. A milestone is checked automatically once the live level reaches it.
 */
public final class LiveMilestone {
    private final int level;
    private final long xpRequired;
    private final boolean checked;

    public LiveMilestone(int level, long xpRequired, boolean checked) {
        this.level = level;
        this.xpRequired = xpRequired;
        this.checked = checked;
    }

    /** The level reached by this step. */
    public int level() {
        return level;
    }

    /** XP needed from the previous level boundary (or the live XP for the next level-up). */
    public long xpRequired() {
        return xpRequired;
    }

    public boolean checked() {
        return checked;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LiveMilestone)) {
            return false;
        }
        LiveMilestone that = (LiveMilestone) o;
        return level == that.level && xpRequired == that.xpRequired && checked == that.checked;
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, xpRequired, checked);
    }

    @Override
    public String toString() {
        return "LiveMilestone{" + level + ", xp=" + xpRequired + ", checked=" + checked + '}';
    }
}
