package com.questcape.core.plan;

import com.questcape.core.TestFixtures;
import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.xp.XpTable;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class QuestCapePlannerTest {
    private final QuestCapeRequirements requirements = QuestCapeCatalog.get();
    private final QuestCapePlanner planner = new QuestCapePlanner();
    private final PlayerStats bakerisbeter = TestFixtures.bakerisbeterStats();

    @Test
    public void bakerisbeterPlanHasTenGoalsAndExpectedTotals() {
        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty());

        assertEquals(10, plan.remainingSkillCount());
        assertEquals(14, plan.metSkillCount());
        assertEquals(24, plan.totalSkillCount());
        assertEquals(65, plan.levelsRemaining());
        assertEquals(3_468_918L, plan.xpRemaining());
        assertEquals(65, plan.totalMilestones());
        assertEquals(0, plan.checkedMilestones());
        assertEquals(3, plan.stages().size());
        assertFalse(plan.allSkillTargetsMet());
    }

    @Test
    public void bakerisbeterGoalsAreStagedFromQuickestToLongest() {
        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty());

        PlanStage quick = plan.stages().get(0);
        assertEquals(PlanStageTier.QUICK_WINS, quick.tier());
        assertEquals(Arrays.asList(Skill.RUNECRAFT, Skill.MAGIC, Skill.THIEVING, Skill.SAILING),
                skills(quick.goals()));
        assertEquals(576_654L, quick.xpRemaining());
        assertEquals(16, quick.levelsRemaining());

        PlanStage core = plan.stages().get(1);
        assertEquals(PlanStageTier.CORE_SKILLING, core.tier());
        assertEquals(Arrays.asList(Skill.WOODCUTTING, Skill.AGILITY, Skill.HUNTER,
                Skill.CONSTRUCTION, Skill.FIREMAKING), skills(core.goals()));
        assertEquals(2_069_936L, core.xpRemaining());
        assertEquals(35, core.levelsRemaining());

        PlanStage grind = plan.stages().get(2);
        assertEquals(PlanStageTier.LONG_GRINDS, grind.tier());
        assertEquals(Arrays.asList(Skill.SLAYER), skills(grind.goals()));
        assertEquals(822_328L, grind.xpRemaining());
        assertEquals(14, grind.levelsRemaining());
    }

    @Test
    public void goalDetailsAndMilestonesMatchOsrsExperienceTable() {
        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty());
        SkillGoal runecraft = plan.firstGoal();

        assertNotNull(runecraft);
        assertEquals(Skill.RUNECRAFT, runecraft.skill());
        assertEquals(55, runecraft.currentLevel());
        assertEquals(60, runecraft.targetLevel());
        assertEquals(5, runecraft.levelsRemaining());
        assertEquals(180_955L, runecraft.currentXp());
        assertEquals(XpTable.xpForLevel(60), runecraft.targetXp());
        assertEquals(92_787L, runecraft.xpRemaining());
        assertEquals(1, runecraft.requirement().keyQuests().size());
        assertEquals("Desert Treasure II - The Fallen Empire", runecraft.requirement().keyQuests().get(0));

        List<Milestone> milestones = runecraft.milestones();
        assertEquals(5, milestones.size());
        assertEquals(Arrays.asList(56, 57, 58, 59, 60), levels(milestones));
        assertEquals(Arrays.asList(3_085L, 19_214L, 21_212L, 23_420L, 25_856L), xpValues(milestones));
        long sum = 0L;
        for (Milestone milestone : milestones) {
            sum += milestone.xpRequired();
            assertFalse(milestone.checked());
        }
        assertEquals(runecraft.xpRemaining(), sum);
    }

    @Test
    public void checklistTicksAreReflectedAndDriveNextGoal() {
        ChecklistState checklist = ChecklistState.empty()
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 56), true)
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 57), true)
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71), true);

        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, checklist);
        assertEquals(3, plan.checkedMilestones());
        SkillGoal runecraft = plan.firstGoal();
        assertEquals(2, runecraft.checkedMilestones());
        assertFalse(runecraft.isChecklistComplete());
        assertEquals(58, runecraft.firstUncheckedMilestone().targetLevel());
        assertEquals(0.4, runecraft.checklistFraction(), 0.0001);
        assertEquals(Skill.RUNECRAFT, plan.nextGoal().skill());

        ChecklistState allRunecraft = checklist
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 58), true)
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 59), true)
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 60), true);
        QuestPlan next = planner.buildPlan(bakerisbeter, requirements, allRunecraft);
        assertTrue(next.firstGoal().isChecklistComplete());
        assertEquals(Skill.MAGIC, next.nextGoal().skill());
    }

    @Test
    public void tickingEveryMilestoneLeavesNextGoalNullUntilHighscoresRefresh() {
        ChecklistState checklist = ChecklistState.empty();
        QuestPlan initial = planner.buildPlan(bakerisbeter, requirements, checklist);
        for (SkillGoal goal : initial.goals()) {
            for (Milestone milestone : goal.milestones()) {
                checklist = checklist.withChecked(
                        ChecklistState.milestoneKey(goal.skill(), milestone.targetLevel()), true);
            }
        }
        QuestPlan allTicked = planner.buildPlan(bakerisbeter, requirements, checklist);
        assertEquals(65, allTicked.checkedMilestones());
        assertEquals(65, allTicked.totalMilestones());
        assertNull(allTicked.nextGoal());
        assertFalse(allTicked.allSkillTargetsMet());
    }

    @Test
    public void refreshedStatsCompleteGoalsAndPruneConfirmedTicks() {
        ChecklistState checklist = ChecklistState.empty()
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71), true)
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 72), true)
                .withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 56), true);
        PlayerStats afterThieving = TestFixtures.withSkill(
                bakerisbeter, Skill.THIEVING, 72, 902_000L);

        ChecklistState pruned = checklist.pruneConfirmed(afterThieving, requirements);
        assertFalse(pruned.isChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71)));
        assertFalse(pruned.isChecked(ChecklistState.milestoneKey(Skill.THIEVING, 72)));
        assertTrue(pruned.isChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, 56)));

        QuestPlan plan = planner.buildPlan(afterThieving, requirements, pruned);
        assertEquals(9, plan.remainingSkillCount());
        assertEquals(15, plan.metSkillCount());
        assertEquals(63, plan.levelsRemaining());
        assertEquals(1, plan.checkedMilestones()); // Runecraft 56 tick remains
        long expectedXp = 3_468_918L - (XpTable.xpForLevel(72) - 758_203L);
        assertEquals(expectedXp, plan.xpRemaining());
    }

    @Test
    public void extraRequirementsAreMetForBakerisbeter() {
        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty());
        List<ExtraRequirement> extras = plan.extras();
        assertEquals(3, extras.size());

        ExtraRequirement combat = findExtra(extras, QuestCapePlanner.EXTRA_COMBAT_LEVEL);
        assertEquals("114", combat.currentValue());
        assertEquals("85", combat.targetValue());
        assertEquals(ExtraRequirement.Status.MET, combat.status());
        assertFalse(combat.isManual());
        assertTrue(combat.isSatisfied());

        ExtraRequirement attackStrength = findExtra(extras, QuestCapePlanner.EXTRA_ATTACK_STRENGTH);
        assertEquals("193 (94 + 99)", attackStrength.currentValue());
        assertEquals("130", attackStrength.targetValue());
        assertEquals(ExtraRequirement.Status.MET, attackStrength.status());
        assertTrue(attackStrength.isSatisfied());

        ExtraRequirement questPoints = findExtra(extras, QuestCapePlanner.EXTRA_QUEST_POINTS);
        assertEquals(ExtraRequirement.Status.MANUAL, questPoints.status());
        assertEquals("Tracked manually", questPoints.currentValue());
        assertEquals("200 QP", questPoints.targetValue());
        assertEquals("extra:quest_points", questPoints.checklistKey());
        assertFalse(questPoints.manuallyChecked());
        assertFalse(questPoints.isSatisfied());
    }

    @Test
    public void liveQuestPointsMakeTheExtraAutomatic() {
        QuestPlan incomplete = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty(), 150);
        ExtraRequirement qp = findExtra(incomplete.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        assertEquals(ExtraRequirement.Status.NOT_MET, qp.status());
        assertFalse(qp.isManual());
        assertEquals("150 QP", qp.currentValue());
        assertEquals("200 QP", qp.targetValue());
        assertNull(qp.checklistKey());
        assertEquals(2, incomplete.completedExtraCount());

        QuestPlan complete = planner.buildPlan(bakerisbeter, requirements, ChecklistState.empty(), 200);
        ExtraRequirement qpMet = findExtra(complete.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        assertEquals(ExtraRequirement.Status.MET, qpMet.status());
        assertEquals("200 QP", qpMet.currentValue());
        assertTrue(qpMet.isSatisfied());
        assertTrue(complete.completedExtraCount() == 3);
    }

    @Test
    public void manualQuestPointsChecklistFlagIsReported() {
        ChecklistState checked = ChecklistState.empty()
                .withChecked(ChecklistState.extraKey(QuestCapePlanner.EXTRA_QUEST_POINTS), true);
        QuestPlan plan = planner.buildPlan(bakerisbeter, requirements, checked);
        ExtraRequirement questPoints = findExtra(plan.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        assertTrue(questPoints.manuallyChecked());
        assertTrue(questPoints.isSatisfied());
        assertEquals(3, plan.completedExtraCount());
    }

    @Test
    public void freshAccountNeedsEverySkillAndFailsCombatChecks() {
        PlayerStats fresh = TestFixtures.freshAccount();
        QuestPlan plan = planner.buildPlan(fresh, requirements, ChecklistState.empty());

        assertEquals(24, plan.remainingSkillCount());
        assertEquals(0, plan.metSkillCount());
        // Catalog skill targets sum to 1596; combat-level/Warriors' Guild gates are tracked as extras.
        assertEquals(1572, plan.levelsRemaining()); // 1596 total target levels - 24 starting levels
        long expectedXp = 0L;
        for (Skill skill : Skill.values()) {
            expectedXp += XpTable.xpForLevel(requirements.targetLevel(skill));
        }
        assertEquals(expectedXp, plan.xpRemaining());
        assertEquals(1572, plan.totalMilestones());
        assertEquals(expectedXp, planner.xpRemaining(fresh, requirements));

        ExtraRequirement combat = findExtra(plan.extras(), QuestCapePlanner.EXTRA_COMBAT_LEVEL);
        assertEquals("1", combat.currentValue());
        assertEquals(ExtraRequirement.Status.NOT_MET, combat.status());
        ExtraRequirement attackStrength = findExtra(plan.extras(), QuestCapePlanner.EXTRA_ATTACK_STRENGTH);
        assertEquals("2 (1 + 1)", attackStrength.currentValue());
        assertEquals(ExtraRequirement.Status.NOT_MET, attackStrength.status());
        assertEquals(0, plan.completedExtraCount());
    }

    @Test
    public void warriorsGuildAlsoAcceptsLevel99InEitherSkill() {
        PlayerStats.Builder builder = PlayerStats.builder().overall(0, 24, 0L);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 1, 0L);
        }
        builder.skill(Skill.ATTACK, 99, XpTable.xpForLevel(99));
        QuestPlan plan = planner.buildPlan(builder.build(), requirements, ChecklistState.empty());
        ExtraRequirement attackStrength = findExtra(plan.extras(), QuestCapePlanner.EXTRA_ATTACK_STRENGTH);
        assertEquals("100 (99 + 1)", attackStrength.currentValue());
        assertEquals(ExtraRequirement.Status.MET, attackStrength.status());
    }

    @Test
    public void maxedAccountHasNoGoalsAndFullXpProgress() {
        PlayerStats maxed = TestFixtures.maxedAccount();
        QuestPlan plan = planner.buildPlan(maxed, requirements, ChecklistState.empty());
        assertTrue(plan.allSkillTargetsMet());
        assertEquals(0, plan.remainingSkillCount());
        assertEquals(24, plan.metSkillCount());
        assertEquals(0L, plan.xpRemaining());
        assertEquals(0, plan.totalMilestones());
        assertNull(plan.firstGoal());
        assertNull(plan.nextGoal());
        assertEquals(0L, planner.xpRemaining(maxed, requirements));

        ExtraRequirement combat = findExtra(plan.extras(), QuestCapePlanner.EXTRA_COMBAT_LEVEL);
        assertEquals("126", combat.currentValue());
        assertEquals(ExtraRequirement.Status.MET, combat.status());
    }

    @Test
    public void stageTierBoundaries() {
        assertEquals(PlanStageTier.QUICK_WINS, QuestCapePlanner.tierFor(0L));
        assertEquals(PlanStageTier.QUICK_WINS, QuestCapePlanner.tierFor(249_999L));
        assertEquals(PlanStageTier.CORE_SKILLING, QuestCapePlanner.tierFor(250_000L));
        assertEquals(PlanStageTier.CORE_SKILLING, QuestCapePlanner.tierFor(499_999L));
        assertEquals(PlanStageTier.LONG_GRINDS, QuestCapePlanner.tierFor(500_000L));
        assertEquals(PlanStageTier.LONG_GRINDS, QuestCapePlanner.tierFor(50_000_000L));
    }

    @Test
    public void planProgressIsClampedAndHandlesZeroBaseline() {
        assertEquals(0.0, PlanProgress.xpProgress(1000L, 1000L), 0.0);
        assertEquals(0.5, PlanProgress.xpProgress(1000L, 500L), 0.0);
        assertEquals(1.0, PlanProgress.xpProgress(1000L, 0L), 0.0);
        assertEquals(0.0, PlanProgress.xpProgress(1000L, 2000L), 0.0);
        assertEquals(1.0, PlanProgress.xpProgress(1000L, -50L), 0.0);
        assertEquals(1.0, PlanProgress.xpProgress(0L, 0L), 0.0);
        assertEquals(0.0, PlanProgress.xpProgress(0L, 10L), 0.0);
        assertEquals(50, PlanProgress.xpPercent(1000L, 500L));
        assertEquals(100, PlanProgress.xpPercent(3_468_918L, 0L));
        assertEquals(0, PlanProgress.xpPercent(3_468_918L, 3_468_918L));
    }

    private static ExtraRequirement findExtra(List<ExtraRequirement> extras, String id) {
        for (ExtraRequirement extra : extras) {
            if (extra.id().equals(id)) {
                return extra;
            }
        }
        throw new AssertionError("Missing extra " + id);
    }

    private static List<Skill> skills(List<SkillGoal> goals) {
        List<Skill> result = new ArrayList<>();
        for (SkillGoal goal : goals) {
            result.add(goal.skill());
        }
        return result;
    }

    private static List<Integer> levels(List<Milestone> milestones) {
        List<Integer> result = new ArrayList<>();
        for (Milestone milestone : milestones) {
            result.add(milestone.targetLevel());
        }
        return result;
    }

    private static List<Long> xpValues(List<Milestone> milestones) {
        List<Long> result = new ArrayList<>();
        for (Milestone milestone : milestones) {
            result.add(milestone.xpRequired());
        }
        return result;
    }
}
