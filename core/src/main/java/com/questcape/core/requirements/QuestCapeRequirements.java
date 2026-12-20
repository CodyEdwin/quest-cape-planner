package com.questcape.core.requirements;

import com.questcape.core.model.Skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The complete set of requirements needed to earn the Quest Cape: one target per
 * skill, a minimum combat level, the Warriors' Guild Attack+Strength gate and the
 * quest points needed for Dragon Slayer II.
 */
public final class QuestCapeRequirements {
    private final Map<Skill, SkillRequirement> skillRequirements;
    private final List<SkillRequirement> orderedRequirements;
    private final int questPointsRequired;
    private final int combatLevelRequired;
    private final int combinedAttackStrengthRequired;
    private final int eitherCombatSkillLevel;

    public QuestCapeRequirements(List<SkillRequirement> requirements,
                                 int questPointsRequired,
                                 int combatLevelRequired,
                                 int combinedAttackStrengthRequired,
                                 int eitherCombatSkillLevel) {
        if (requirements == null) {
            throw new IllegalArgumentException("requirements must not be null");
        }
        EnumMap<Skill, SkillRequirement> bySkill = new EnumMap<>(Skill.class);
        for (SkillRequirement requirement : requirements) {
            if (requirement == null) {
                throw new IllegalArgumentException("requirements contains null");
            }
            if (bySkill.put(requirement.skill(), requirement) != null) {
                throw new IllegalArgumentException("Duplicate requirement for " + requirement.skill());
            }
        }
        List<SkillRequirement> ordered = new ArrayList<>(Skill.COUNT);
        for (Skill skill : Skill.values()) {
            SkillRequirement requirement = bySkill.get(skill);
            if (requirement == null) {
                throw new IllegalArgumentException("Missing requirement for " + skill);
            }
            ordered.add(requirement);
        }
        this.skillRequirements = Collections.unmodifiableMap(bySkill);
        this.orderedRequirements = Collections.unmodifiableList(ordered);
        this.questPointsRequired = questPointsRequired;
        this.combatLevelRequired = combatLevelRequired;
        this.combinedAttackStrengthRequired = combinedAttackStrengthRequired;
        this.eitherCombatSkillLevel = eitherCombatSkillLevel;
    }

    /** Requirements in {@link Skill} declaration order (all 24 skills). */
    public List<SkillRequirement> all() {
        return orderedRequirements;
    }

    public SkillRequirement requirement(Skill skill) {
        return skillRequirements.get(skill);
    }

    public int targetLevel(Skill skill) {
        return skillRequirements.get(skill).targetLevel();
    }

    public int questPointsRequired() {
        return questPointsRequired;
    }

    public int combatLevelRequired() {
        return combatLevelRequired;
    }

    public int combinedAttackStrengthRequired() {
        return combinedAttackStrengthRequired;
    }

    public int eitherCombatSkillLevel() {
        return eitherCombatSkillLevel;
    }
}
