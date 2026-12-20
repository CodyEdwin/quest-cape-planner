package com.questcape.core.plan;

import com.questcape.core.model.Skill;

import java.util.Objects;

/**
 * A single level-up step inside a skill goal (for example Runecraft 55 to 56).
 * Checking a milestone does not change the synced highscores; it records that the
 * player has finished that step.
 */
public final class Milestone {
    private final Skill skill;
    private final int targetLevel;
    private final long xpRequired;
    private final boolean checked;

    public Milestone(Skill skill, int targetLevel, long xpRequired, boolean checked) {
        this.skill = skill;
        this.targetLevel = targetLevel;
        this.xpRequired = xpRequired;
        this.checked = checked;
    }

    public Skill skill() {
        return skill;
    }

    /** The level reached by completing this step. */
    public int targetLevel() {
        return targetLevel;
    }

    /** XP needed from the previous level boundary (or the synced XP for the first step). */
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
        if (!(o instanceof Milestone)) {
            return false;
        }
        Milestone that = (Milestone) o;
        return targetLevel == that.targetLevel
                && xpRequired == that.xpRequired
                && checked == that.checked
                && skill == that.skill;
    }

    @Override
    public int hashCode() {
        return Objects.hash(skill, targetLevel, xpRequired, checked);
    }
}
