package net.runelite.questcapeplanner.plan;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.requirements.SkillRequirement;
import com.questcape.core.xp.XpTable;
import net.runelite.questcapeplanner.data.CharacterSnapshot;
import net.runelite.questcapeplanner.data.TrackedCharacter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Live plan for the logged-in character. Combines the shared core Quest Cape plan
 * (using live levels and live quest points) with progress measured from the character's
 * saved baseline: every level gained in an unmet skill after the baseline counts toward
 * progress, and checklists are ticked automatically from the live levels.
 */
public final class LivePlan {
    private final TrackedCharacter character;
    private final CharacterSnapshot snapshot;
    private final QuestPlan questPlan;
    private final int initialLevelsNeeded;
    private final int levelsGained;
    private final double progressFraction;
    private final int percent;
    private final Map<Skill, List<LiveMilestone>> milestones;

    private LivePlan(TrackedCharacter character, CharacterSnapshot snapshot, QuestPlan questPlan,
                     int initialLevelsNeeded, int levelsGained, double progressFraction,
                     int percent, Map<Skill, List<LiveMilestone>> milestones) {
        this.character = character;
        this.snapshot = snapshot;
        this.questPlan = questPlan;
        this.initialLevelsNeeded = initialLevelsNeeded;
        this.levelsGained = levelsGained;
        this.progressFraction = progressFraction;
        this.percent = percent;
        this.milestones = milestones;
    }

    public static LivePlan build(TrackedCharacter character, CharacterSnapshot snapshot,
                                 QuestCapePlanner planner, QuestCapeRequirements requirements) {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(planner, "planner");
        Objects.requireNonNull(requirements, "requirements");

        PlayerStats stats = snapshot.stats();
        QuestPlan questPlan = planner.buildPlan(stats, requirements, ChecklistState.empty(),
                snapshot.questPoints());

        int initial = 0;
        int gained = 0;
        for (SkillRequirement requirement : requirements.all()) {
            Skill skill = requirement.skill();
            int target = requirement.targetLevel();
            int baseline = character.baselineLevel(skill);
            if (baseline >= target) {
                continue;
            }
            initial += target - baseline;
            int cappedNow = Math.min(stats.level(skill), target);
            if (cappedNow > baseline) {
                gained += cappedNow - baseline;
            }
        }
        double fraction = initial <= 0
                ? 1.0
                : Math.max(0.0, Math.min(1.0, (double) gained / (double) initial));
        int percent = (int) Math.round(fraction * 100.0);

        Map<Skill, List<LiveMilestone>> milestones = new EnumMap<>(Skill.class);
        for (SkillGoal goal : questPlan.goals()) {
            Skill skill = goal.skill();
            int target = goal.targetLevel();
            int currentLevel = goal.currentLevel();
            long currentXp = goal.currentXp();
            int baselineLevel = character.baselineLevel(skill);
            long baselineXp = character.baselineXp(skill);
            int startLevel = Math.min(baselineLevel, currentLevel);

            List<LiveMilestone> list = new ArrayList<>(Math.max(0, target - startLevel));
            for (int level = startLevel + 1; level <= target; level++) {
                boolean checked = level <= currentLevel;
                long previousXp;
                if (level == currentLevel + 1) {
                    // Next level-up: count from the live XP (partial level progress matters).
                    previousXp = currentXp;
                } else if (level == startLevel + 1) {
                    // First step of the journey: from the recorded baseline XP.
                    previousXp = startLevel == baselineLevel
                            ? baselineXp : XpTable.xpForLevel(startLevel);
                } else {
                    previousXp = XpTable.xpForLevel(level - 1);
                }
                long needed = Math.max(0L, XpTable.xpForLevel(level) - previousXp);
                list.add(new LiveMilestone(level, needed, checked));
            }
            milestones.put(skill, Collections.unmodifiableList(list));
        }

        return new LivePlan(character, snapshot, questPlan, initial, gained, fraction, percent, milestones);
    }

    public TrackedCharacter character() {
        return character;
    }

    public CharacterSnapshot snapshot() {
        return snapshot;
    }

    public PlayerStats stats() {
        return snapshot.stats();
    }

    public int questPoints() {
        return snapshot.questPoints();
    }

    /** The shared core Quest Cape plan computed from live levels and live quest points. */
    public QuestPlan questPlan() {
        return questPlan;
    }

    /** Levels needed across unmet skills at the moment tracking started for this character. */
    public int initialLevelsNeeded() {
        return initialLevelsNeeded;
    }

    /** Levels gained in Quest Cape skills since the baseline was recorded. */
    public int levelsGained() {
        return levelsGained;
    }

    /** Exact level-based progress fraction in [0, 1] (gained / initial levels needed). */
    public double progressFraction() {
        return progressFraction;
    }

    public int percent() {
        return percent;
    }

    public boolean allSkillTargetsMet() {
        return questPlan.allSkillTargetsMet();
    }

    public int levelsRemaining() {
        return questPlan.levelsRemaining();
    }

    /** Baseline-to-target checklist for an active goal, ticked automatically from live levels. */
    public List<LiveMilestone> milestonesFor(Skill skill) {
        List<LiveMilestone> list = milestones.get(skill);
        return list == null ? Collections.emptyList() : list;
    }

    public int checkedMilestones(Skill skill) {
        int checked = 0;
        for (LiveMilestone milestone : milestonesFor(skill)) {
            if (milestone.checked()) {
                checked++;
            }
        }
        return checked;
    }

    public int totalMilestones(Skill skill) {
        return milestonesFor(skill).size();
    }

    public double progressFor(Skill skill) {
        int total = totalMilestones(skill);
        return total == 0 ? 1.0 : (double) checkedMilestones(skill) / (double) total;
    }

    /** First milestone not yet ticked for {@code skill}, or {@code null} when none remains. */
    public LiveMilestone firstUncheckedMilestone(Skill skill) {
        for (LiveMilestone milestone : milestonesFor(skill)) {
            if (!milestone.checked()) {
                return milestone;
            }
        }
        return null;
    }
}
