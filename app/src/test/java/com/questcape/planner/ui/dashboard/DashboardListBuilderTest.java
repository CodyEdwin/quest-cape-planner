package com.questcape.planner.ui.dashboard;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.ExtraRequirement;
import com.questcape.core.plan.PlanProgress;
import com.questcape.core.plan.PlanStageTier;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.xp.XpTable;
import com.questcape.planner.data.Profile;

import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class DashboardListBuilderTest {
    private final QuestCapeRequirements requirements = QuestCapeCatalog.get();
    private final QuestCapePlanner planner = new QuestCapePlanner();
    private final DashboardListBuilder builder = new DashboardListBuilder();

    @Test
    public void buildsSummaryNextStepExtrasAndStagesForTwoSkillGap() {
        PlayerStats stats = mostlyMaxedWithRunecraftAndSailingGaps();
        long baseline = planner.xpRemaining(stats, requirements);
        Profile profile = profile(stats, baseline, ChecklistState.empty());

        QuestPlan plan = planner.buildPlan(stats, requirements, profile.checklist());
        List<DashboardItem> items = builder.build(profile, plan, Collections.emptySet());

        SummaryItem summary = firstOfType(items, SummaryItem.class);
        assertNotNull(summary);
        assertEquals(0, summary.percent());
        assertEquals(22, summary.metSkillCount());
        assertEquals(24, summary.totalSkillCount());
        assertEquals(2, summary.remainingSkillCount());
        assertEquals(13, summary.levelsRemaining());
        assertEquals(baseline, summary.xpRemaining());
        assertEquals(0, summary.checkedMilestones());
        assertEquals(13, summary.totalMilestones());
        assertFalse(summary.allSkillTargetsMet());

        NextStepItem next = firstOfType(items, NextStepItem.class);
        assertNotNull(next);
        assertFalse(next.isRefreshPrompt());
        assertEquals(Skill.RUNECRAFT, next.skill());
        assertEquals(56, next.milestoneLevel());
        assertEquals(3_085L, next.xpToMilestone());
        assertEquals(0, next.checkedSteps());
        assertEquals(5, next.totalSteps());

        ExtrasItem extras = firstOfType(items, ExtrasItem.class);
        assertNotNull(extras);
        assertEquals(3, extras.extras().size());
        assertEquals(ExtraRequirement.Status.MET, extras.extras().get(0).status());
        assertEquals(ExtraRequirement.Status.MANUAL, extras.extras().get(2).status());

        StageHeaderItem header = firstOfType(items, StageHeaderItem.class);
        assertNotNull(header);
        assertEquals(PlanStageTier.QUICK_WINS, header.tier());
        assertEquals(2, header.goalCount());

        // summary + next step + extras + quick-wins header + Runecraft + Sailing
        assertEquals(6, items.size());
    }

    @Test
    public void expandsRequestedGoalAndOrdersGoalsByRemainingXp() {
        PlayerStats stats = mostlyMaxedWithRunecraftAndSailingGaps();
        long baseline = planner.xpRemaining(stats, requirements);
        Profile profile = profile(stats, baseline, ChecklistState.empty());
        QuestPlan plan = planner.buildPlan(stats, requirements, profile.checklist());

        Set<Skill> expanded = new HashSet<>();
        expanded.add(Skill.SAILING);
        List<DashboardItem> items = builder.build(profile, plan, expanded);

        GoalItem runecraft = goal(items, Skill.RUNECRAFT);
        GoalItem sailing = goal(items, Skill.SAILING);
        assertNotNull(runecraft);
        assertNotNull(sailing);
        assertFalse(runecraft.expanded());
        assertTrue(sailing.expanded());
        // Runecraft needs less XP than Sailing, so it must come first.
        assertTrue(items.indexOf(runecraft) < items.indexOf(sailing));
    }

    @Test
    public void allTickedChecklistsSwitchNextStepToRefreshPrompt() {
        PlayerStats stats = mostlyMaxedWithRunecraftAndSailingGaps();
        ChecklistState checklist = ChecklistState.empty();
        for (int level = 56; level <= 60; level++) {
            checklist = checklist.withChecked(ChecklistState.milestoneKey(Skill.RUNECRAFT, level), true);
        }
        for (int level = 58; level <= 65; level++) {
            checklist = checklist.withChecked(ChecklistState.milestoneKey(Skill.SAILING, level), true);
        }
        QuestPlan plan = planner.buildPlan(stats, requirements, checklist);
        long baseline = planner.xpRemaining(stats, requirements);
        Profile profile = profile(stats, baseline, checklist);

        List<DashboardItem> items = builder.build(profile, plan, Collections.emptySet());
        SummaryItem summary = firstOfType(items, SummaryItem.class);
        assertEquals(13, summary.checkedMilestones());
        assertEquals(13, summary.totalMilestones());
        assertFalse(summary.allSkillTargetsMet());

        NextStepItem next = firstOfType(items, NextStepItem.class);
        assertNotNull(next);
        assertTrue(next.isRefreshPrompt());
        assertEquals(13, next.totalSteps());
    }

    @Test
    public void maxedAccountShowsAllMetWithoutNextStepOrStages() {
        PlayerStats.Builder statsBuilder = PlayerStats.builder().overall(1, 2277, 0L);
        for (Skill skill : Skill.values()) {
            statsBuilder.skill(skill, 99, XpTable.xpForLevel(99));
        }
        PlayerStats stats = statsBuilder.build();
        Profile profile = profile(stats, 0L, ChecklistState.empty());
        QuestPlan plan = planner.buildPlan(stats, requirements, profile.checklist());
        List<DashboardItem> items = builder.build(profile, plan, Collections.<Skill>emptySet());

        SummaryItem summary = firstOfType(items, SummaryItem.class);
        assertNotNull(summary);
        assertTrue(summary.allSkillTargetsMet());
        assertEquals(100, summary.percent());
        assertEquals(24, summary.metSkillCount());
        assertEquals(0, summary.remainingSkillCount());
        assertEquals(0L, summary.xpRemaining());

        // Only the summary and extras cards remain.
        assertEquals(2, items.size());
        assertEquals(null, firstOfType(items, NextStepItem.class));
        assertEquals(null, firstOfType(items, StageHeaderItem.class));
        assertNotNull(firstOfType(items, ExtrasItem.class));
    }

    @Test
    public void progressPercentTracksBaselineToRemaining() {
        assertEquals(0, PlanProgress.xpPercent(242_960L, 242_960L));
        assertEquals(50, PlanProgress.xpPercent(242_960L, 121_480L));
        assertEquals(100, PlanProgress.xpPercent(242_960L, 0L));
    }

    private static PlayerStats mostlyMaxedWithRunecraftAndSailingGaps() {
        PlayerStats.Builder statsBuilder = PlayerStats.builder().overall(1, 1700, 300_000_000L);
        for (Skill skill : Skill.values()) {
            statsBuilder.skill(skill, 99, XpTable.xpForLevel(99));
        }
        statsBuilder.skill(Skill.RUNECRAFT, 55, 180_955L);
        statsBuilder.skill(Skill.SAILING, 57, 206_468L);
        return statsBuilder.build();
    }

    private static Profile profile(PlayerStats stats, long baseline, ChecklistState checklist) {
        return new Profile("test-id", "Main", "bakerisbeter", stats, 1L, 2L, baseline, checklist);
    }

    private static GoalItem goal(List<DashboardItem> items, Skill skill) {
        for (DashboardItem item : items) {
            if (item instanceof GoalItem && ((GoalItem) item).skill() == skill) {
                return (GoalItem) item;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends DashboardItem> T firstOfType(List<DashboardItem> items, Class<T> type) {
        for (DashboardItem item : items) {
            if (type.isInstance(item)) {
                return (T) item;
            }
        }
        return null;
    }
}
