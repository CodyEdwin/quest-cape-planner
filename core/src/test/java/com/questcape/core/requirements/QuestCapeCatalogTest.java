package com.questcape.core.requirements;

import com.questcape.core.model.Skill;

import org.junit.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class QuestCapeCatalogTest {

    @Test
    public void catalogCoversAll24Skills() {
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        assertEquals(Skill.COUNT, requirements.all().size());
        for (Skill skill : Skill.values()) {
            SkillRequirement requirement = requirements.requirement(skill);
            assertEquals(skill, requirement.skill());
            assertTrue(requirement.targetLevel() >= 2 && requirement.targetLevel() <= 99);
            assertFalse("Missing key quest for " + skill, requirement.keyQuests().isEmpty());
            assertTrue("Expected at least 3 training paths for " + skill,
                    requirement.trainingOptions().size() >= 3);
            java.util.Set<String> titles = new java.util.HashSet<>();
            for (TrainingOption option : requirement.trainingOptions()) {
                assertFalse(option.tag().isEmpty());
                assertFalse(option.title().isEmpty());
                assertFalse(option.detail().isEmpty());
                assertTrue("Duplicate training option title for " + skill + ": " + option.title(),
                        titles.add(option.title()));
            }
        }
    }

    @Test
    public void constructionOffersExpensiveFastBalancedAndBudgetPaths() {
        List<TrainingOption> options = QuestCapeCatalog.get()
                .requirement(Skill.CONSTRUCTION).trainingOptions();
        assertTrue(options.size() >= 3);
        boolean hasTables = false;
        boolean hasLarders = false;
        boolean hasMahoganyHomes = false;
        for (TrainingOption option : options) {
            String text = option.title() + " " + option.detail();
            if (text.contains("Mahogany tables")) {
                hasTables = true;
                assertTrue(option.tag().toLowerCase(java.util.Locale.US).contains("expensive"));
            }
            if (text.contains("Oak larders")) {
                hasLarders = true;
            }
            if (text.contains("Mahogany Homes")) {
                hasMahoganyHomes = true;
            }
        }
        assertTrue(hasTables);
        assertTrue(hasLarders);
        assertTrue(hasMahoganyHomes);
    }

    @Test
    public void sailingAndHunterIncludeNonCombatSkillPaths() {
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        List<TrainingOption> sailing = requirements.requirement(Skill.SAILING).trainingOptions();
        assertTrue(sailing.size() >= 3);
        String sailingText = optionsText(sailing);
        assertTrue(sailingText.contains("Barracuda Trials"));
        assertTrue(sailingText.contains("Courier tasks"));
        assertTrue(sailingText.contains("Shipwreck salvaging"));

        List<TrainingOption> hunter = requirements.requirement(Skill.HUNTER).trainingOptions();
        assertTrue(hunter.size() >= 4);
        String hunterText = optionsText(hunter);
        assertTrue(hunterText.contains("Maniacal monkeys"));
        assertTrue(hunterText.contains("chinchompas"));
        assertTrue(hunterText.contains("salamanders"));
        assertTrue(hunterText.contains("Birdhouse"));
    }

    private static String optionsText(List<TrainingOption> options) {
        StringBuilder builder = new StringBuilder();
        for (TrainingOption option : options) {
            builder.append(option.tag()).append(' ')
                    .append(option.title()).append(' ')
                    .append(option.detail()).append('\n');
        }
        return builder.toString();
    }

    @Test
    public void targetsMatchDecember2026QuestPointCapeMinimums() {
        Map<Skill, Integer> expected = new EnumMap<>(Skill.class);
        expected.put(Skill.ATTACK, 50);
        expected.put(Skill.HITPOINTS, 50);
        expected.put(Skill.MINING, 70);
        expected.put(Skill.STRENGTH, 60);
        expected.put(Skill.AGILITY, 70);
        expected.put(Skill.SMITHING, 72);
        expected.put(Skill.DEFENCE, 65);
        expected.put(Skill.HERBLORE, 70);
        expected.put(Skill.FISHING, 60);
        expected.put(Skill.RANGED, 62);
        expected.put(Skill.THIEVING, 72);
        expected.put(Skill.COOKING, 72);
        expected.put(Skill.PRAYER, 50);
        expected.put(Skill.CRAFTING, 70);
        expected.put(Skill.FIREMAKING, 75);
        expected.put(Skill.MAGIC, 75);
        expected.put(Skill.FLETCHING, 70);
        expected.put(Skill.WOODCUTTING, 74);
        expected.put(Skill.RUNECRAFT, 60);
        expected.put(Skill.SLAYER, 74);
        expected.put(Skill.FARMING, 70);
        expected.put(Skill.CONSTRUCTION, 70);
        expected.put(Skill.HUNTER, 70);
        expected.put(Skill.SAILING, 65);

        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        for (Skill skill : Skill.values()) {
            assertEquals("Target for " + skill, expected.get(skill).intValue(), requirements.targetLevel(skill));
        }
        int sum = 0;
        for (int target : expected.values()) {
            sum += target;
        }
        assertEquals(1596, sum);
    }

    @Test
    public void includesBoostNotesForMiningAndFishing() {
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        assertTrue(requirements.requirement(Skill.MINING).hasNote());
        assertTrue(requirements.requirement(Skill.FISHING).hasNote());
        assertTrue(requirements.requirement(Skill.MINING).note().contains("Song of the Elves"));
        assertTrue(requirements.requirement(Skill.FISHING).note().contains("The Fremennik Exiles"));
    }

    @Test
    public void includesNonSkillRequirements() {
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        assertEquals(200, requirements.questPointsRequired());
        assertEquals(85, requirements.combatLevelRequired());
        assertEquals(130, requirements.combinedAttackStrengthRequired());
        assertEquals(99, requirements.eitherCombatSkillLevel());
    }
}
