package com.questcape.core.requirements;

import com.questcape.core.model.Skill;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Built-in Quest Cape requirements, training paths and notes.
 *
 * <p>Targets are the minimum skill levels required to complete every quest and earn
 * the Quest Cape, sourced from the OSRS Wiki "Quest point cape" and
 * "Quests/Requirements by skill" pages (checked December 2026). Mining 70 and
 * Fishing 60 are the unboosted levels needed for Song of the Elves and The Fremennik
 * Exiles; the highest raw requirements are 72 Mining and 62 Fishing, which can be
 * covered with temporary boosts.</p>
 *
 * <p>Every skill lists several training paths (fast/expensive, budget, relaxed/AFK,
 * minigame, profit) sourced from the OSRS Wiki training guides so players can pick
 * what fits their budget and attention span instead of one default method.</p>
 */
public final class QuestCapeCatalog {
    private static final String MIDDOT = " \u00b7 ";

    private static final QuestCapeRequirements REQUIREMENTS = build();

    private QuestCapeCatalog() {
    }

    public static QuestCapeRequirements get() {
        return REQUIREMENTS;
    }

    private static QuestCapeRequirements build() {
        List<SkillRequirement> requirements = new ArrayList<>(Skill.COUNT);

        requirements.add(req(Skill.ATTACK, 50, "", quests("Sins of the Father"),
                opt("Fast" + MIDDOT + "active", "Scurrius (Varrock Sewers)",
                        "Rat boss with strong combat XP for mid-level accounts; every kill trains Attack, Strength, Defence and Hitpoints. His spine can be made into a bone shortbow."),
                opt("Relaxed" + MIDDOT + "absorption", "Nightmare Zone",
                        "AFK melee with absorption potions and your best offensive prayers; Dharok's or Guthan's works well for sustain."),
                opt("Passive" + MIDDOT + "Slayer", "Slayer tasks",
                        "Set Attack XP and use the best scimitar or whip you can equip; you train Slayer at the same time.")));

        requirements.add(req(Skill.HITPOINTS, 50, "", quests("Dragon Slayer II"),
                opt("Passive" + MIDDOT + "free", "Any combat training",
                        "Every 1 damage dealt in melee, Ranged or Magic grants 1.33 Hitpoints XP, so questing, Slayer and bossing add up quickly."),
                opt("Fast" + MIDDOT + "active", "Scurrius",
                        "High-damage rat boss under Varrock; lots of combat XP per hour including Hitpoints from around level 20 combat."),
                opt("Relaxed" + MIDDOT + "AFK", "Nightmare Zone",
                        "Absorption potions give 20-minute AFK windows; Hitpoints XP arrives automatically with the combat XP.")));

        requirements.add(req(Skill.MINING, 70,
                "70 unboosted is needed for Song of the Elves. 72 is the highest quest requirement (Making Friends with My Arm, boostable).",
                quests("Song of the Elves"),
                opt("Fast" + MIDDOT + "low profit", "Power-mine iron (60+, Mining Guild)",
                        "Drop the ore and mine the 3-rock iron formation; the Mining Guild halves respawn times. Best XP without tick manipulation."),
                opt("Relaxed" + MIDDOT + "profit", "Motherlode Mine (30+)",
                        "Mine pay-dirt, clean it at the hopper and spend nuggets on the prospector outfit and coal bag. Much lower effort."),
                opt("Minigame" + MIDDOT + "rewards", "Volcanic Mine (50+, Fossil Island)",
                        "Team up in the Volcanic Mine for solid XP and reward points toward the prospector kit, coal bag and dragon pickaxe.")));

        requirements.add(req(Skill.STRENGTH, 60, "", quests("The Path of Glouphrie"),
                opt("Fast" + MIDDOT + "active", "Scurrius",
                        "Use the Aggressive style on the Varrock rat boss; strong melee XP for mid-level accounts."),
                opt("Relaxed" + MIDDOT + "AFK", "Nightmare Zone (Dharok's)",
                        "Set up Dharok's at low HP with absorption potions, or Guthan's for healing; very AFK Strength XP."),
                opt("Passive" + MIDDOT + "Slayer", "Slayer tasks",
                        "Use the best Strength weapon you can (abyssal bludgeon, abyssal dagger, Saradomin sword) while working through Slayer.")));

        requirements.add(req(Skill.AGILITY, 70,
                "69 is needed for Secrets of the North; 70 for Song of the Elves.",
                quests("Song of the Elves"),
                opt("Fast" + MIDDOT + "risky", "Wilderness Agility Course (52+)",
                        "Fastest XP from 47 to 62; lap tickets and loot help, but player killers roam the Wilderness, so bring nothing you can't lose."),
                opt("Balanced" + MIDDOT + "marks", "Seers' Village rooftop (60+)",
                        "Relaxed rooftop laps with a chance at Marks of Grace for Graceful; you can High Alch between obstacles."),
                opt("Active" + MIDDOT + "profit", "Hallowed Sepulchre (52+, Sins of the Father)",
                        "Floors 1-2 carry you toward 70 and floor 3 opens at 72. High XP and valuable loot if you master the traps.")));

        requirements.add(req(Skill.SMITHING, 72,
                "70 is needed for Song of the Elves; 72 is the highest quest requirement.",
                quests("The Blood Moon Rises"),
                opt("Fast" + MIDDOT + "expensive", "Blast Furnace gold bars (40+)",
                        "Smelt gold ore with goldsmith gauntlets and ice gloves. Great XP and semi-AFK, but usually loses money on ore versus bars."),
                opt("Minigame" + MIDDOT + "budget", "Giants' Foundry (15+, Sleeping Giants)",
                        "Forge swords from cheap metal bars and items; much cheaper than gold, with Smiths' Uniform rewards. Mithril-adamantite mixes are a good balance."),
                opt("Slow" + MIDDOT + "profit", "Blast Furnace adamantite bars (70+)",
                        "Smelt adamantite bars with a coal bag and ice gloves. Much slower XP, but usually profitable and very AFK.")));

        requirements.add(req(Skill.DEFENCE, 65, "", quests("King's Ransom"),
                opt("Fast" + MIDDOT + "active", "Scurrius",
                        "Fight the Varrock rat boss on Defensive; plenty of Defence XP per hour for mid-level accounts."),
                opt("Passive" + MIDDOT + "Slayer", "Slayer tasks",
                        "Use Defensive melee or Longrange on tasks (or a dwarf multicannon for passive Defence XP); trains Slayer at the same time."),
                opt("Relaxed" + MIDDOT + "AFK", "Nightmare Zone or Sand Crabs",
                        "Absorption potions in NMZ or cheap crabs on Defensive; slow and low-effort, ideal while doing something else.")));

        requirements.add(req(Skill.HERBLORE, 70, "", quests("Song of the Elves"),
                opt("Fast" + MIDDOT + "GE supplies", "Prayer potions (38+) & super restores (63+)",
                        "Buy unfinished potions and secondaries on the GE; use an amulet of chemistry or prescription goggles to save supplies. Fast, but margins change daily."),
                opt("Cheaper" + MIDDOT + "DIY herbs", "Grow herbs, then mix your own potions",
                        "Run ranarr (32), toadflax (38) or snapdragon (62) with Farming and turn them into potions with bought secondaries; far cheaper, but gated by herb runs."),
                opt("Minigame" + MIDDOT + "no supplies", "Mastering Mixology (60+, Children of the Sun)",
                        "Aldarin minigame that needs no herbs or secondaries. Steady XP plus rewards spent on potion packs and reagents.")));

        requirements.add(req(Skill.FISHING, 60,
                "60 unboosted is needed for The Fremennik Exiles. 62 is the highest quest requirement (Swan Song, boostable).",
                quests("The Fremennik Exiles"),
                opt("Fast" + MIDDOT + "bonus XP", "Barbarian fishing (48+, Otto's Grotto)",
                        "Fish leaping trout, salmon and sturgeon with a barbarian rod; solid XP plus small Agility and Strength XP. Best with tick manipulation."),
                opt("Minigame" + MIDDOT + "rewards", "Tempoross (35+)",
                        "Crew the boss on the official Tempoross worlds; good XP plus fish, planks and unique rewards. Lower effort than tick fishing."),
                opt("Simple" + MIDDOT + "cheap", "Fly fishing (20+)",
                        "Trout and salmon at Barbarian Village or Shilo Village (after the quest); cheap, simple and easy to pair with other skilling.")));

        requirements.add(req(Skill.RANGED, 62, "", quests("The Curse of Arrav"),
                opt("Fast" + MIDDOT + "active", "Scurrius with bone shortbow (50-75)",
                        "The rat boss is the fastest non-chin/cannon method at mid levels once you craft the bone shortbow from his spine; use Rapid."),
                opt("Fastest" + MIDDOT + "expensive", "Chinning maniacal monkeys (45+, MM2 chapter II)",
                        "Buy chinchompas and throw them at maniacal monkeys in Kruk's Dungeon; the fastest Ranged XP in the game, but costly in chins and prayer potions."),
                opt("Low effort" + MIDDOT + "cheap", "Gemstone Crab with darts or knives",
                        "Attack the Gemstone Crab with cheap darts, knives or a shortbow; very low attention and no supply cost beyond ammo."),
                opt("Passive" + MIDDOT + "Slayer", "Slayer with blowpipe or crossbow",
                        "Use Ranged on tasks with the toxic blowpipe or best crossbow; a dwarf multicannon also adds passive Ranged XP on many tasks.")));

        requirements.add(req(Skill.THIEVING, 72,
                "70 is needed for Desert Treasure II.",
                quests("While Guthix Sleeps"),
                opt("Fast" + MIDDOT + "click-heavy", "Blackjacking Menaphite Thugs (65+, The Feud)",
                        "Knock out and pickpocket the thugs in southern Pollnivneach; fastest XP from 65 to 84+, but needs full attention."),
                opt("Active" + MIDDOT + "profit", "Stealing artefacts (49+)",
                        "Steal artefacts from Port Piscarilius houses and hand them to Captain Khaled; fast, profitable and the best choice from 49 to 65."),
                opt("Minigame" + MIDDOT + "balanced", "Pyramid Plunder (61+)",
                        "Loot urns and chests in Sophanem (start Icthlarin's Little Helper); XP scales with level and you can keep artefacts and the odd pharaoh's sceptre.")));

        requirements.add(req(Skill.COOKING, 72, "", quests("The Blood Moon Rises"),
                opt("Fast" + MIDDOT + "cheap", "Jugs of wine (35+)",
                        "Combine grapes with jugs of water; very fast XP, but wines burn until level 68, so only make enough for the next level before then."),
                opt("Relaxed" + MIDDOT + "cheap", "Monkfish or karambwan at Hosidius (62+/30+)",
                        "Cook at the Hosidius kitchen range (easy Kourend diary) for a lower burn rate; monkfish need 62, karambwan need Tai Bwo Wannai Trio. Cheap and semi-AFK."),
                opt("Fastest" + MIDDOT + "active", "1-tick karambwan (30+, Tai Bwo Wannai Trio)",
                        "Hold down 1 and rapidly use raw karambwan on a range at Rogues' Den or the Myths' Guild; fastest Cooking XP, requires focus and the quest.")));

        requirements.add(req(Skill.PRAYER, 50, "", quests("The Great Brain Robbery"),
                opt("Fast" + MIDDOT + "hosted altar", "Gilded altar with dragon bones (W330)",
                        "Use a lit gilded altar on the official house-party world (W330), or build one at 75 Construction; dragon bones are far cheaper than superior bones for most players."),
                opt("Cheaper" + MIDDOT + "risky", "Chaos Altar in the Wilderness",
                        "Offer bones at the Chaos Temple altar (level 38 Wilderness); 350% XP with a 50% chance not to consume each bone, but player killers roam - bring cheap gear."),
                opt("Safe" + MIDDOT + "slow", "Ectofuntus (Ghosts Ahoy)",
                        "Grind bones and worship with buckets of slime and ectoplasm in Port Phasmatys; 400% XP per bone and completely safe, but slow.")));

        requirements.add(req(Skill.CRAFTING, 70, "", quests("Monkey Madness II"),
                opt("Fast" + MIDDOT + "pricey", "Green d'hide bodies (63+) or battlestaves (54+)",
                        "Compare green dragonhide bodies with air/fire battlestaves on the GE; battlestaves are often cheaper and Zaff sells discounted ones with the Varrock diary."),
                opt("Fast" + MIDDOT + "high capital", "Cutting gems (43+ diamonds, 55+ dragonstones)",
                        "Cut diamonds or dragonstones with a chisel (and a jeweller's chisel if you have one); very fast XP but gem prices decide your loss."),
                opt("Cheap" + MIDDOT + "relaxed", "Blow molten glass (46+ unpowered orbs)",
                        "Buy molten glass and blow unpowered orbs or lenses with a glassblowing pipe; low capital and semi-AFK, just slower.")));

        requirements.add(req(Skill.FIREMAKING, 75, "", quests("Desert Treasure II - The Fallen Empire"),
                opt("Minigame" + MIDDOT + "rewarding", "Wintertodt (50+)",
                        "Subdue Wintertodt on the official worlds; low cost, decent XP plus crates, the pyromancer outfit and passive Woodcutting XP."),
                opt("Fast" + MIDDOT + "cheap", "Burn yew logs (60+)",
                        "Burn yews at a forester's campfire next to a bank such as the GE or Rogues' Den; simple, low-effort XP at a moderate cost."),
                opt("Cheapest" + MIDDOT + "relaxed", "Burn maple logs (45+)",
                        "Maples are much cheaper than yews and still give steady XP at a forester's campfire; slower, and good for AFK training.")));

        requirements.add(req(Skill.MAGIC, 75, "", quests("Desert Treasure II - The Fallen Empire", "Dragon Slayer II"),
                opt("Fast" + MIDDOT + "rune cost", "Burst dust devils or jellies (62+/70+)",
                        "After Desert Treasure I, use Smoke Burst (62) or Ice Burst (70) on dust devils (65 Slayer) or warped jellies in the Catacombs; drops often cover runes."),
                opt("Low effort" + MIDDOT + "profit", "High Level Alchemy while skilling (55+)",
                        "Alch profitable items (battlestaves, rune armour, jewellery) while doing Agility, Woodcutting or Farming; almost free XP and can profit."),
                opt("Ultra-AFK" + MIDDOT + "slow", "Splashing",
                        "Wear negative Magic attack gear and autocast a low-level spell on a trapped monster or crab; one interaction every 20 minutes, slow XP.")));

        requirements.add(req(Skill.FLETCHING, 70, "", quests("The Blood Moon Rises"),
                opt("Cheap" + MIDDOT + "relaxed", "String yew or maple longbows (65+/55+)",
                        "Buy unstrung bows and bowstrings, then string them; cheap XP, more AFK when fletching the bows yourself, faster if you just string."),
                opt("Fast" + MIDDOT + "cheap", "Broad bolts (55+)",
                        "Attach feathers to unfinished broad bolts bought from Slayer masters; very fast, click-heavy and usually cheap."),
                opt("Zero-time" + MIDDOT + "click-heavy", "Fletch darts",
                        "Buy dart tips and feathers and assemble darts (or enable Make-X for a calmer pace); can be done while running between other activities.")));

        requirements.add(req(Skill.WOODCUTTING, 74,
                "71 is needed for Grim Tales; 74 is the highest quest requirement.",
                quests("The Blood Moon Rises"),
                opt("Fast" + MIDDOT + "low profit", "Teak trees on Fossil Island (35+, Bone Voyage)",
                        "Cut teaks at the Fossil Island hardwood patches; fastest conventional XP, especially with tick manipulation, but the logs are cheap."),
                opt("Balanced" + MIDDOT + "profit", "Sulliusceps (65+, Bone Voyage)",
                        "Low-effort mushroom trees in the Tar Swamp; strong XP without tick manipulation plus fossils and other loot."),
                opt("Relaxed" + MIDDOT + "profit", "Blisterwood (62+, Sins of the Father) or yews (60+)",
                        "Blisterwood in Darkmeyer never depletes; yews at the Woodcutting Guild or GE are just as relaxed and sell for profit.")));

        requirements.add(req(Skill.RUNECRAFT, 60, "", quests("Desert Treasure II - The Fallen Empire"),
                opt("Minigame" + MIDDOT + "rewarding", "Guardians of the Rift (27+, Temple of the Eye)",
                        "Play the rift minigame for good XP, runes and rewards like Raiments of the Eye and the colossal pouch; low intensity."),
                opt("Fastest" + MIDDOT + "click-heavy", "Lava runes (23+)",
                        "Craft lava runes at the Fire Altar with earth runes and a binding necklace (or Magic Imbue); fastest XP, especially with essence runners."),
                opt("Profit" + MIDDOT + "lower effort", "Ourania Altar / ZMI (any level)",
                        "Run pure essence to the Ourania Altar on worlds 327 or 480; random runes sell for profit and it is much calmer than lavas.")));

        requirements.add(req(Skill.SLAYER, 74,
                "69 is needed for Monkey Madness II; 74 is the highest quest requirement.",
                quests("The Blood Moon Rises"),
                opt("Best XP" + MIDDOT + "tasks", "Duradel (100 combat) or Nieve (85 combat)",
                        "Take tasks from Duradel in Shilo Village or Nieve/Steve, block and skip slow tasks, and extend good ones like dust devils and nechryael."),
                opt("Fast" + MIDDOT + "rune cost", "Bursting dust devils & jellies",
                        "Use Ice Burst or Ice Barrage on dust devils (65+) and warped jellies in the Catacombs of Kourend; huge XP and drops usually pay for runes."),
                opt("Profit" + MIDDOT + "variety", "Konar quo Maten (75 combat)",
                        "Konar in Mount Karuulm hands out brimstone keys and valuable tasks; less pure XP/hr than Duradel but great profit and variety.")));

        requirements.add(req(Skill.FARMING, 70, "", quests("Song of the Elves"),
                opt("Fastest" + MIDDOT + "daily", "Tree & fruit tree runs (15+)",
                        "Plant the best maple/yew (45/60) and papaya (57) saplings plus mahogany hardwoods (55) with ultracompost and payments; huge XP for a few minutes a day."),
                opt("Profit" + MIDDOT + "frequent", "Herb runs (32+ ranarr, 38+ toadflax, 62+ snapdragon)",
                        "Plant herbs with ultracompost every 80 minutes; cheap Farming XP that usually profits, especially with Attas seeds in the Farming Guild."),
                opt("Active" + MIDDOT + "focused", "Tithe Farm (34+)",
                        "Water and harvest crops south of Hosidius; focused XP and points for the farmer's outfit, herb sack, seed box and auto-weed.")));

        requirements.add(req(Skill.CONSTRUCTION, 70, "", quests("Song of the Elves"),
                opt("Fastest" + MIDDOT + "very expensive", "Mahogany tables (52+) with Demon butler",
                        "Build and remove mahogany tables in your POH while the Demon butler fetches planks; around 1M+ XP/hr, but mahogany planks cost a fortune."),
                opt("Balanced" + MIDDOT + "cheaper", "Oak larders (33+) with a butler",
                        "Build and remove oak larders instead of mahogany furniture; roughly half the XP/hr of mahogany tables but far cheaper per XP."),
                opt("Budget" + MIDDOT + "relaxed", "Mahogany Homes contracts",
                        "Repair furniture for clients around Falador, Varrock, Ardougne and Hosidius (requires a POH; talk to Amy in Falador). Much cheaper and less click-intensive, with Carpenter points for the outfit and plank sack.")));

        requirements.add(req(Skill.HUNTER, 70, "", quests("Song of the Elves"),
                opt("Low effort" + MIDDOT + "steady", "Maniacal monkeys (60+, Monkey Madness II)",
                        "Set deadfall traps with bananas in Kruk's Dungeon; interact every 25-30 seconds for relaxed, consistent XP."),
                opt("Fast" + MIDDOT + "profit", "Red chinchompas (63+, Eagles' Peak)",
                        "Catch carnivorous chinchompas at the Feldip Hills or Tlati Rainforest (after Children of the Sun); 80K-100K+ XP/hr at 63 and profitable, but busy."),
                opt("Balanced" + MIDDOT + "cheap", "Red salamanders (59+) / black salamanders (67+)",
                        "Use net traps south of the Ourania Cave, then black salamanders in the Wilderness Bone Yard at 67+; cheap traps and solid XP."),
                opt("Passive" + MIDDOT + "cheap", "Birdhouse runs (5+)",
                        "Fill birdhouses on Fossil Island (Bone Voyage) every 50 minutes for passive Hunter XP, nests and seeds with almost no effort.")));

        requirements.add(req(Skill.SAILING, 65,
                "62 is needed for Fallen From Grace; 65 for The Graveyard.",
                quests("The Graveyard"),
                opt("Fastest" + MIDDOT + "repeatable", "Barracuda Trials (30+)",
                        "Run The Tempor Tantrum (30-54), then The Jubbly Jive (55-71); the fastest repeatable Sailing XP, especially with upgraded sails."),
                opt("Relaxed" + MIDDOT + "routes", "Courier tasks & sea charting",
                        "Take courier contracts from port notice boards and complete sea charting tasks from the captain's log; use the Summer Shore route (after Troubled Tortugans) and the Rellekka route from 62."),
                opt("Low input", "Shipwreck salvaging (15+)",
                        "Salvage shipwrecks with a crew; improves a lot at 42 Sailing and is the go-to low-attention alternative to courier runs and Barracuda Trials.")));

        return new QuestCapeRequirements(
                requirements,
                /* questPointsRequired */ 200,
                /* combatLevelRequired (Dream Mentor) */ 85,
                /* combinedAttackStrengthRequired (Warriors' Guild) */ 130,
                /* eitherCombatSkillLevel */ 99);
    }

    private static SkillRequirement req(Skill skill, int targetLevel, String note,
                                        List<String> keyQuests, TrainingOption... options) {
        return new SkillRequirement(skill, targetLevel, keyQuests, note, Arrays.asList(options));
    }

    private static TrainingOption opt(String tag, String title, String detail) {
        return new TrainingOption(tag, title, detail);
    }

    private static List<String> quests(String... names) {
        return Arrays.asList(names);
    }
}
