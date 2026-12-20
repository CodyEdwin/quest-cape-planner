package com.questcape.core.requirements;

import com.questcape.core.model.Skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Quest Cape skill target for a single skill, with the quests that justify it,
 * boost caveats and a training suggestion.
 */
public final class SkillRequirement {
    private final Skill skill;
    private final int targetLevel;
    private final List<String> keyQuests;
    private final String note;
    private final String trainingTip;

    public SkillRequirement(Skill skill, int targetLevel, List<String> keyQuests,
                            String note, String trainingTip) {
        if (skill == null) {
            throw new IllegalArgumentException("skill must not be null");
        }
        if (targetLevel < 2 || targetLevel > 99) {
            throw new IllegalArgumentException("targetLevel out of range: " + targetLevel);
        }
        if (keyQuests == null || keyQuests.isEmpty()) {
            throw new IllegalArgumentException("keyQuests must not be empty for " + skill);
        }
        for (String quest : keyQuests) {
            if (quest == null || quest.trim().isEmpty()) {
                throw new IllegalArgumentException("keyQuests contains a blank entry for " + skill);
            }
        }
        if (note == null || trainingTip == null) {
            throw new IllegalArgumentException("note and trainingTip must not be null");
        }
        this.skill = skill;
        this.targetLevel = targetLevel;
        this.keyQuests = Collections.unmodifiableList(new ArrayList<>(keyQuests));
        this.note = note;
        this.trainingTip = trainingTip;
    }

    public Skill skill() {
        return skill;
    }

    public int targetLevel() {
        return targetLevel;
    }

    /** Quests that justify this target (the highest-requirement quests for the skill). */
    public List<String> keyQuests() {
        return keyQuests;
    }

    /** Optional caveat, e.g. boosts or the next-highest requirement. Empty when none. */
    public String note() {
        return note;
    }

    public boolean hasNote() {
        return !note.isEmpty();
    }

    public String trainingTip() {
        return trainingTip;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SkillRequirement)) {
            return false;
        }
        SkillRequirement that = (SkillRequirement) o;
        return targetLevel == that.targetLevel
                && skill == that.skill
                && keyQuests.equals(that.keyQuests)
                && note.equals(that.note)
                && trainingTip.equals(that.trainingTip);
    }

    @Override
    public int hashCode() {
        return Objects.hash(skill, targetLevel, keyQuests, note, trainingTip);
    }
}
