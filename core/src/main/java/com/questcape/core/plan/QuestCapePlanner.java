package com.questcape.core.plan;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.requirements.SkillRequirement;
import com.questcape.core.xp.XpTable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure planning engine: compares synced highscores against the Quest Cape catalog
 * and produces a staged, checklist-aware plan. Pure Java, no Android dependencies.
 */
public final class QuestCapePlanner {
    /** Goals needing strictly less XP than this land in QUICK_WINS. */
    public static final long QUICK_WIN_THRESHOLD_XP = 250_000L;
    /** Goals needing strictly less XP than this land in CORE_SKILLING; the rest are LONG_GRINDS. */
    public static final long CORE_SKILLING_THRESHOLD_XP = 500_000L;

    public static final String EXTRA_COMBAT_LEVEL = "combat_level";
    public static final String EXTRA_ATTACK_STRENGTH = "attack_strength";
    public static final String EXTRA_QUEST_POINTS = "quest_points";

    /** Total XP still required to reach every Quest Cape skill target. */
    public long xpRemaining(PlayerStats stats, QuestCapeRequirements requirements) {
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(requirements, "requirements");
        long remaining = 0L;
        for (SkillRequirement requirement : requirements.all()) {
            int target = requirement.targetLevel();
            long targetXp = XpTable.xpForLevel(target);
            long currentXp = stats.xp(requirement.skill());
            if (currentXp < targetXp) {
                remaining += targetXp - currentXp;
            }
        }
        return remaining;
    }

    public QuestPlan buildPlan(PlayerStats stats, QuestCapeRequirements requirements,
                               ChecklistState checklist) {
        // Negative quest points means "quest points are not exposed" (manual checkbox, as in the Android app).
        return buildPlan(stats, requirements, checklist, -1);
    }

    /**
     * Plans with live quest points (for clients that can read the quest-point varp). When
     * {@code liveQuestPoints >= 0} the quest point extra becomes an automatic met/not-met row
     * instead of a manual checkbox.
     */
    public QuestPlan buildPlan(PlayerStats stats, QuestCapeRequirements requirements,
                               ChecklistState checklist, int liveQuestPoints) {
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(checklist, "checklist");

        Map<PlanStageTier, List<SkillGoal>> grouped = new EnumMap<>(PlanStageTier.class);
        for (PlanStageTier tier : PlanStageTier.values()) {
            grouped.put(tier, new ArrayList<>());
        }

        int metSkills = 0;
        for (SkillRequirement requirement : requirements.all()) {
            Skill skill = requirement.skill();
            if (stats.level(skill) >= requirement.targetLevel()) {
                metSkills++;
                continue;
            }
            SkillGoal goal = buildGoal(stats, requirement, checklist);
            grouped.get(tierFor(goal.xpRemaining())).add(goal);
        }

        List<PlanStage> stages = new ArrayList<>();
        Comparator<SkillGoal> order = Comparator
                .comparingLong(SkillGoal::xpRemaining)
                .thenComparingInt(goal -> goal.skill().ordinal());
        for (PlanStageTier tier : PlanStageTier.values()) {
            List<SkillGoal> goals = grouped.get(tier);
            if (goals.isEmpty()) {
                continue;
            }
            goals.sort(order);
            stages.add(new PlanStage(tier, goals));
        }

        List<ExtraRequirement> extras = buildExtras(stats, requirements, checklist, liveQuestPoints);
        return new QuestPlan(stats, stages, extras, metSkills, Skill.COUNT);
    }

    public static PlanStageTier tierFor(long xpRemaining) {
        if (xpRemaining < QUICK_WIN_THRESHOLD_XP) {
            return PlanStageTier.QUICK_WINS;
        }
        if (xpRemaining < CORE_SKILLING_THRESHOLD_XP) {
            return PlanStageTier.CORE_SKILLING;
        }
        return PlanStageTier.LONG_GRINDS;
    }

    private static SkillGoal buildGoal(PlayerStats stats, SkillRequirement requirement,
                                       ChecklistState checklist) {
        Skill skill = requirement.skill();
        int currentLevel = stats.level(skill);
        long currentXp = stats.xp(skill);
        int targetLevel = requirement.targetLevel();
        long targetXp = XpTable.xpForLevel(targetLevel);

        List<Milestone> milestones = new ArrayList<>(Math.max(0, targetLevel - currentLevel));
        for (int level = currentLevel + 1; level <= targetLevel; level++) {
            long xpRequired = level == currentLevel + 1
                    ? XpTable.xpForLevel(level) - currentXp
                    : XpTable.xpBetween(level - 1, level);
            xpRequired = Math.max(0L, xpRequired);
            boolean checked = checklist.isChecked(ChecklistState.milestoneKey(skill, level));
            milestones.add(new Milestone(skill, level, xpRequired, checked));
        }
        return new SkillGoal(requirement, currentLevel, currentXp, targetXp, milestones);
    }

    private static List<ExtraRequirement> buildExtras(PlayerStats stats,
                                                      QuestCapeRequirements requirements,
                                                      ChecklistState checklist,
                                                      int liveQuestPoints) {
        List<ExtraRequirement> extras = new ArrayList<>(3);

        int combat = stats.combatLevel();
        int requiredCombat = requirements.combatLevelRequired();
        extras.add(new ExtraRequirement(
                EXTRA_COMBAT_LEVEL,
                "Combat level " + requiredCombat,
                "Dream Mentor requires combat level " + requiredCombat + ".",
                String.valueOf(combat),
                String.valueOf(requiredCombat),
                combat >= requiredCombat ? ExtraRequirement.Status.MET : ExtraRequirement.Status.NOT_MET,
                false,
                null));

        int attack = stats.level(Skill.ATTACK);
        int strength = stats.level(Skill.STRENGTH);
        int combined = attack + strength;
        int requiredCombined = requirements.combinedAttackStrengthRequired();
        int either = requirements.eitherCombatSkillLevel();
        boolean warriorsGuild = combined >= requiredCombined || attack >= either || strength >= either;
        extras.add(new ExtraRequirement(
                EXTRA_ATTACK_STRENGTH,
                "Attack + Strength " + requiredCombined,
                "While Guthix Sleeps requires access to the Warriors' Guild ("
                        + requiredCombined + " combined, or " + either + " in either skill).",
                combined + " (" + attack + " + " + strength + ")",
                String.valueOf(requiredCombined),
                warriorsGuild ? ExtraRequirement.Status.MET : ExtraRequirement.Status.NOT_MET,
                false,
                null));

        int requiredQuestPoints = requirements.questPointsRequired();
        if (liveQuestPoints >= 0) {
            boolean questPointsMet = liveQuestPoints >= requiredQuestPoints;
            extras.add(new ExtraRequirement(
                    EXTRA_QUEST_POINTS,
                    "Quest points " + requiredQuestPoints,
                    "Dragon Slayer II requires " + requiredQuestPoints + " quest points.",
                    liveQuestPoints + " QP",
                    requiredQuestPoints + " QP",
                    questPointsMet ? ExtraRequirement.Status.MET : ExtraRequirement.Status.NOT_MET,
                    false,
                    null));
        } else {
            String questPointsKey = ChecklistState.extraKey(EXTRA_QUEST_POINTS);
            extras.add(new ExtraRequirement(
                    EXTRA_QUEST_POINTS,
                    "Quest points " + requiredQuestPoints,
                    "Dragon Slayer II requires " + requiredQuestPoints
                            + " quest points. Highscores do not expose quest points, so tick this yourself once you have enough.",
                    "Tracked manually",
                    requiredQuestPoints + " QP",
                    ExtraRequirement.Status.MANUAL,
                    checklist.isChecked(questPointsKey),
                    questPointsKey));
        }

        return extras;
    }
}
