package com.questcape.core.requirements;

import com.questcape.core.model.Skill;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Built-in Quest Cape requirements and training notes.
 *
 * <p>Targets are the minimum skill levels required to complete every quest and earn
 * the Quest Cape, sourced from the OSRS Wiki "Quest point cape" and
 * "Quests/Requirements by skill" pages (checked December 2026). Mining 70 and
 * Fishing 60 are the unboosted levels needed for Song of the Elves and The Fremennik
 * Exiles; the highest raw requirements are 72 Mining and 62 Fishing, which can be
 * covered with temporary boosts.</p>
 */
public final class QuestCapeCatalog {
    private static final QuestCapeRequirements REQUIREMENTS = build();

    private QuestCapeCatalog() {
    }

    public static QuestCapeRequirements get() {
        return REQUIREMENTS;
    }

    private static QuestCapeRequirements build() {
        List<SkillRequirement> requirements = new ArrayList<>(Skill.COUNT);

        requirements.add(req(Skill.ATTACK, 50, "",
                "Train through Slayer or Nightmare Zone; use the strongest weapon you can equip.",
                "Sins of the Father"));
        requirements.add(req(Skill.HITPOINTS, 50, "",
                "Comes passively from combat and Slayer; quests alone will cover it.",
                "Dragon Slayer II"));
        requirements.add(req(Skill.MINING, 70,
                "70 unboosted is needed for Song of the Elves. 72 is the highest quest requirement (Making Friends with My Arm, boostable).",
                "Power-mine iron at the Mining Guild (60+) or take a relaxed pace at Motherlode Mine (30+).",
                "Song of the Elves"));
        requirements.add(req(Skill.STRENGTH, 60, "",
                "Train through Slayer or Nightmare Zone (Guthan's/Dharok's help at higher levels).",
                "The Path of Glouphrie"));
        requirements.add(req(Skill.AGILITY, 70,
                "69 is needed for Secrets of the North; 70 for Song of the Elves.",
                "Run the Seers' Village rooftop course (60+) or Hallowed Sepulchre (52+, after Sins of the Father).",
                "Song of the Elves"));
        requirements.add(req(Skill.SMITHING, 72,
                "70 is needed for Song of the Elves; 72 is the highest quest requirement.",
                "Smith gold bars at the Blast Furnace with goldsmith gauntlets, or play Giants' Foundry (30+).",
                "The Blood Moon Rises"));
        requirements.add(req(Skill.DEFENCE, 65, "",
                "Levels with melee combat and Slayer; use defensive gear if you want faster Defence XP.",
                "King's Ransom"));
        requirements.add(req(Skill.HERBLORE, 70, "",
                "Make the best potions you can (prayer potions, super restores) and fund herbs with farming runs.",
                "Song of the Elves"));
        requirements.add(req(Skill.FISHING, 60,
                "60 unboosted is needed for The Fremennik Exiles. 62 is the highest quest requirement (Swan Song, boostable).",
                "Fly-fish at Barbarian Village (20+) or play Tempoross (35+) for XP and rewards.",
                "The Fremennik Exiles"));
        requirements.add(req(Skill.RANGED, 62, "",
                "Train at Sand Crabs or in the Nightmare Zone with a shortbow or crossbow.",
                "The Curse of Arrav"));
        requirements.add(req(Skill.THIEVING, 72,
                "70 is needed for Desert Treasure II.",
                "Blackjack Menaphite Thugs (65+) or run Pyramid Plunder (61+); Dorgesh-Kaan chests (52+) are more relaxed.",
                "While Guthix Sleeps"));
        requirements.add(req(Skill.COOKING, 72, "",
                "Cook monkfish at the Hosidius kitchen (62+); wines are fast XP once you stop burning them.",
                "The Blood Moon Rises"));
        requirements.add(req(Skill.PRAYER, 50, "",
                "Bury big bones or use a gilded altar with dragon bones once you can afford them.",
                "The Great Brain Robbery"));
        requirements.add(req(Skill.CRAFTING, 70, "",
                "Craft green or blue dragonhide bodies (63+/71+) or blow glass into orbs.",
                "Monkey Madness II"));
        requirements.add(req(Skill.FIREMAKING, 75, "",
                "Play Wintertodt (50+) or burn yew logs (60+) and maple logs.",
                "Desert Treasure II - The Fallen Empire"));
        requirements.add(req(Skill.MAGIC, 75, "",
                "Burst dust devils in the Catacombs of Kourend (70+, after Desert Treasure I) or High Alch while training other skills.",
                "Desert Treasure II - The Fallen Empire", "Dragon Slayer II"));
        requirements.add(req(Skill.FLETCHING, 70, "",
                "String yew or maple longbows (65+/55+) or fletch broad bolts (55+).",
                "The Blood Moon Rises"));
        requirements.add(req(Skill.WOODCUTTING, 74,
                "71 is needed for Grim Tales; 74 is the highest quest requirement.",
                "Chop Sulliusceps (65+, after Bone Voyage) or teak logs on Fossil Island (35+).",
                "The Blood Moon Rises"));
        requirements.add(req(Skill.RUNECRAFT, 60, "",
                "Play Guardians of the Rift (after Temple of the Eye) or use the ZMI/Ourania altar (50+).",
                "Desert Treasure II - The Fallen Empire"));
        requirements.add(req(Skill.SLAYER, 74,
                "69 is needed for Monkey Madness II; 74 is the highest quest requirement.",
                "Take tasks from Duradel (100 combat, Shilo Village) or Nieve (85 combat); burst dust devil and nechryael tasks.",
                "The Blood Moon Rises"));
        requirements.add(req(Skill.FARMING, 70, "",
                "Run herbs, trees and fruit trees; Tithe Farm (34+) gives focused XP and the farming outfit.",
                "Song of the Elves"));
        requirements.add(req(Skill.CONSTRUCTION, 70, "",
                "Build and remove mahogany tables (52+) with a Demon butler in your player-owned house.",
                "Song of the Elves"));
        requirements.add(req(Skill.HUNTER, 70, "",
                "Catch red chinchompas (63+) or maniacal monkeys (60+, after Monkey Madness II); birdhouse runs add passive XP.",
                "Song of the Elves"));
        requirements.add(req(Skill.SAILING, 65,
                "62 is needed for Fallen From Grace; 65 for The Graveyard.",
                "Barracuda Trials - The Jubbly Jive (55-71) is the fastest repeatable XP. Courier tasks and shipwreck salvaging are slower-paced options.",
                "The Graveyard"));

        return new QuestCapeRequirements(
                requirements,
                /* questPointsRequired */ 200,
                /* combatLevelRequired (Dream Mentor) */ 85,
                /* combinedAttackStrengthRequired (Warriors' Guild) */ 130,
                /* eitherCombatSkillLevel */ 99);
    }

    private static SkillRequirement req(Skill skill, int targetLevel, String note,
                                        String trainingTip, String... keyQuests) {
        return new SkillRequirement(skill, targetLevel, Arrays.asList(keyQuests), note, trainingTip);
    }
}
