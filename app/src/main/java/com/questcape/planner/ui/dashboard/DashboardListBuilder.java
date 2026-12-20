package com.questcape.planner.ui.dashboard;

import com.questcape.core.model.Skill;
import com.questcape.core.plan.Milestone;
import com.questcape.core.plan.PlanProgress;
import com.questcape.core.plan.PlanStage;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.planner.data.Profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Pure mapping from a {@link Profile} + {@link QuestPlan} to the flat list of
 * dashboard rows. Kept free of Android types so it can be unit tested on the JVM.
 */
public final class DashboardListBuilder {

    public List<DashboardItem> build(Profile profile, QuestPlan plan, Set<Skill> expandedSkills) {
        List<DashboardItem> items = new ArrayList<>();

        int percent = PlanProgress.xpPercent(profile.baselineXpRemaining(), plan.xpRemaining());
        items.add(new SummaryItem(
                percent,
                plan.metSkillCount(),
                plan.totalSkillCount(),
                plan.remainingSkillCount(),
                plan.levelsRemaining(),
                plan.xpRemaining(),
                plan.checkedMilestones(),
                plan.totalMilestones(),
                plan.allSkillTargetsMet()));

        SkillGoal nextGoal = plan.nextGoal();
        if (nextGoal != null) {
            Milestone milestone = nextGoal.firstUncheckedMilestone();
            if (milestone != null) {
                items.add(NextStepItem.milestone(
                        nextGoal.skill(),
                        nextGoal.currentLevel(),
                        nextGoal.targetLevel(),
                        milestone.targetLevel(),
                        milestone.xpRequired(),
                        nextGoal.checkedMilestones(),
                        nextGoal.milestoneCount()));
            }
        } else if (!plan.goals().isEmpty()) {
            items.add(NextStepItem.refreshPrompt(plan.totalMilestones()));
        }

        items.add(new ExtrasItem(plan.extras()));

        for (PlanStage stage : plan.stages()) {
            items.add(new StageHeaderItem(
                    stage.tier(),
                    stage.goals().size(),
                    stage.levelsRemaining(),
                    stage.xpRemaining()));
            for (SkillGoal goal : stage.goals()) {
                items.add(new GoalItem(goal, expandedSkills.contains(goal.skill())));
            }
        }
        return items;
    }
}
