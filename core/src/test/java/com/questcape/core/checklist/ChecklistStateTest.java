package com.questcape.core.checklist;

import com.questcape.core.TestFixtures;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class ChecklistStateTest {
    private final QuestCapeRequirements requirements = QuestCapeCatalog.get();

    @Test
    public void emptyStateIsEmpty() {
        assertTrue(ChecklistState.empty().isEmpty());
        assertFalse(ChecklistState.empty().isChecked(ChecklistState.milestoneKey(Skill.AGILITY, 63)));
    }

    @Test
    public void withCheckedIsImmutableAndIdempotent() {
        ChecklistState empty = ChecklistState.empty();
        ChecklistState one = empty.withChecked("AGILITY:63", true);
        assertNotSame(empty, one);
        assertTrue(one.isChecked("AGILITY:63"));
        assertTrue(empty.isEmpty());

        ChecklistState same = one.withChecked("AGILITY:63", true);
        assertTrue(one == same);

        ChecklistState removed = one.withChecked("AGILITY:63", false);
        assertFalse(removed.isChecked("AGILITY:63"));
        assertTrue(removed.isEmpty());
    }

    @Test
    public void ofFiltersNullAndEmptyKeys() {
        ChecklistState state = ChecklistState.of(Arrays.asList(null, "", "AGILITY:63", "AGILITY:63", "extra:quest_points"));
        assertEquals(2, state.keys().size());
        assertTrue(state.isChecked("AGILITY:63"));
        assertTrue(state.isChecked(ChecklistState.extraKey("quest_points")));
    }

    @Test
    public void pruneRemovesConfirmedAndOutOfRangeMilestonesButKeepsExtras() {
        ChecklistState state = ChecklistState.empty()
                .withChecked(ChecklistState.milestoneKey(Skill.AGILITY, 63), true)
                .withChecked(ChecklistState.milestoneKey(Skill.AGILITY, 66), true)
                .withChecked(ChecklistState.milestoneKey(Skill.AGILITY, 67), true)
                .withChecked(ChecklistState.milestoneKey(Skill.AGILITY, 75), true)
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71), true)
                .withChecked(ChecklistState.extraKey("quest_points"), true);

        PlayerStats refreshed = TestFixtures.withSkill(
                TestFixtures.bakerisbeterStats(), Skill.AGILITY, 66, 540_000L);
        ChecklistState pruned = state.pruneConfirmed(refreshed, requirements);

        assertFalse(pruned.isChecked("AGILITY:63")); // now confirmed by highscores
        assertFalse(pruned.isChecked("AGILITY:66")); // now confirmed by highscores
        assertTrue(pruned.isChecked("AGILITY:67"));  // still ahead of synced level
        assertFalse(pruned.isChecked("AGILITY:75")); // above target level 70
        assertTrue(pruned.isChecked("THIEVING:71")); // current 70 < 71, target 72
        assertTrue(pruned.isChecked("extra:quest_points")); // manual extra kept
    }

    @Test
    public void pruneKeepsUnknownKeysAndHandlesCompletedSkills() {
        ChecklistState state = ChecklistState.empty()
                .withChecked("custom:keep", true)
                .withChecked("not-a-skill-key", true)
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71), true);
        PlayerStats thievingDone = TestFixtures.withSkill(
                TestFixtures.bakerisbeterStats(), Skill.THIEVING, 72, 901_000L);
        ChecklistState pruned = state.pruneConfirmed(thievingDone, requirements);
        assertTrue(pruned.isChecked("custom:keep"));
        assertTrue(pruned.isChecked("not-a-skill-key"));
        assertFalse(pruned.isChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71)));
    }

    @Test
    public void pruneReturnsSameInstanceWhenNothingChanges() {
        ChecklistState state = ChecklistState.empty()
                .withChecked(ChecklistState.milestoneKey(Skill.THIEVING, 71), true);
        ChecklistState result = state.pruneConfirmed(TestFixtures.bakerisbeterStats(), requirements);
        assertTrue(state == result);
    }
}
