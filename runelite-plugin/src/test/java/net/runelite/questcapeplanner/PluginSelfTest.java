package net.runelite.questcapeplanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.HiscoresParser;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;
import com.questcape.core.plan.ExtraRequirement;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.requirements.TrainingOption;
import com.questcape.core.xp.XpTable;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.questcapeplanner.data.CharacterSnapshot;
import net.runelite.questcapeplanner.data.CharacterTracker;
import net.runelite.questcapeplanner.data.GsonCharacterStore;
import net.runelite.questcapeplanner.data.TrackedCharacter;
import net.runelite.questcapeplanner.plan.LiveMilestone;
import net.runelite.questcapeplanner.plan.LivePlan;
import net.runelite.questcapeplanner.ui.Format;
import net.runelite.questcapeplanner.ui.QuestFonts;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Standalone self-test for the RuneLite plugin's non-UI layers and bundled resources:
 * fonts, plugin descriptor, shared planner (live QP overload), per-character baseline
 * storage/tracker, and live baseline-to-current progress/milestones.
 */
public final class PluginSelfTest {
    private static final long BAKERISBETER_XP_REMAINING = 3_468_918L;
    private static int passed;

    private PluginSelfTest() {
    }

    public static void main(String[] args) throws Exception {
        testFontsAndResources();
        testPluginDescriptor();
        testCorePlannerAndLiveQuestPoints();
        testFormatting();
        testCharacterStore();
        testCharacterTracker();
        testLivePlanAtBaseline();
        testLivePlanCountsNextLevels();
        testLivePlanIgnoresLevelsAboveTarget();
        testLivePlanAllTargetsMetAtStart();
        testLivePlanQuestPointsLive();
        System.out.println("PluginSelfTest: " + passed + " groups passed");
    }

    // ------------------------------------------------------------------
    // Resources / metadata
    // ------------------------------------------------------------------

    private static void testFontsAndResources() throws Exception {
        String[] resources = {
                "/net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Regular.ttf",
                "/net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Bold.ttf",
                "/net/runelite/questcapeplanner/fonts/OFL.txt"
        };
        for (String resource : resources) {
            try (InputStream in = PluginSelfTest.class.getResourceAsStream(resource)) {
                check(in != null, "missing resource " + resource);
                byte[] bytes = readAll(in);
                check(bytes.length > 4000, "resource too small: " + resource);
                if (resource.endsWith(".ttf")) {
                    check(bytes.length > 2_000_000, "font looks truncated: " + resource);
                    check((bytes[0] & 0xFF) == 0x00 && (bytes[1] & 0xFF) == 0x01
                            && (bytes[2] & 0xFF) == 0x00 && (bytes[3] & 0xFF) == 0x00,
                            "not a TrueType font: " + resource);
                }
            }
        }
        QuestFonts.register();
        QuestFonts.regular(10f);
        QuestFonts.bold(10f);
        passed++;
        System.out.println("  fonts/resources OK (bundled font loaded on this host: "
                + QuestFonts.isUsingBundledFont() + ")");
    }

    private static void testPluginDescriptor() {
        PluginDescriptor descriptor = QuestCapePlannerPlugin.class.getAnnotation(PluginDescriptor.class);
        check(descriptor != null, "missing @PluginDescriptor");
        check("Quest Cape Planner".equals(descriptor.name()), "unexpected plugin name");
        check(descriptor.enabledByDefault(), "plugin should be enabled by default");
        check(descriptor.tags().length >= 3, "expected search tags");
        passed++;
        System.out.println("  plugin descriptor OK: " + descriptor.name());
    }

    // ------------------------------------------------------------------
    // Core planner (shared)
    // ------------------------------------------------------------------

    private static void testCorePlannerAndLiveQuestPoints() throws Exception {
        PlayerStats stats = fixtureStats();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        QuestCapePlanner planner = new QuestCapePlanner();

        QuestPlan plan = planner.buildPlan(stats, requirements, ChecklistState.empty(), 150);
        check(stats.overallLevel() == 1771, "total level");
        check(stats.combatLevel() == 114, "combat level");
        check(plan.remainingSkillCount() == 10, "10 remaining skills");
        check(plan.levelsRemaining() == 65, "65 remaining levels");
        check(plan.xpRemaining() == BAKERISBETER_XP_REMAINING, "XP remaining");
        check(plan.totalMilestones() == 65, "65 milestones");
        check(plan.stages().size() == 3, "3 stages");
        check(plan.firstGoal().skill() == Skill.RUNECRAFT, "Runecraft is first");
        check(plan.firstGoal().firstUncheckedMilestone().xpRequired() == 3_085L, "first milestone XP");
        check(plan.completedExtraCount() == 2, "combat + attack/strength met, 150 QP not met");

        ExtraRequirement qp150 = findExtra(plan.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        check(qp150.status() == ExtraRequirement.Status.NOT_MET, "150 QP not met");
        check(!qp150.isManual(), "live QP extra is automatic");
        check("150 QP".equals(qp150.currentValue()), "live QP current value");

        QuestPlan plan200 = planner.buildPlan(stats, requirements, ChecklistState.empty(), 200);
        ExtraRequirement qp200 = findExtra(plan200.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        check(qp200.status() == ExtraRequirement.Status.MET, "200 QP met");
        check(plan200.completedExtraCount() == 3, "all extras met with 200 QP");

        // Legacy manual path (used by the Android app) stays intact.
        QuestPlan manual = planner.buildPlan(stats, requirements, ChecklistState.empty());
        check(findExtra(manual.extras(), QuestCapePlanner.EXTRA_QUEST_POINTS).isManual(),
                "3-arg buildPlan keeps manual QP for the app");

        SkillGoal construction = null;
        for (SkillGoal goal : plan.goals()) {
            if (goal.skill() == Skill.CONSTRUCTION) {
                construction = goal;
            }
        }
        check(construction != null, "Construction goal");
        List<TrainingOption> options = construction.requirement().trainingOptions();
        check(options.size() >= 3, "Construction needs multiple training paths");
        String titles = options.toString();
        check(titles.contains("Mahogany tables"), "Mahogany tables path");
        check(titles.contains("Oak larders"), "Oak larders path");
        check(titles.contains("Mahogany Homes"), "Mahogany Homes path");
        for (Skill skill : Skill.values()) {
            check(requirements.requirement(skill).trainingOptions().size() >= 3,
                    "3+ training paths for " + skill);
        }
        passed++;
        System.out.println("  planner/catalog + live quest points OK");
    }

    private static void testFormatting() {
        check("3.47M".equals(Format.compactXp(3_468_918L)), "compact XP");
        check("92,787".equals(Format.number(92_787L)), "number format");
        check("42%".equals(Format.percent(0.424)), "percent");
        check("just now".equals(Format.relativeTime(1_000L, 1_500L)), "relative time");
        passed++;
    }

    // ------------------------------------------------------------------
    // Per-character baselines
    // ------------------------------------------------------------------

    private static void testCharacterStore() throws Exception {
        Path dir = Files.createTempDirectory("qcp-char-store-test");
        try {
            File file = dir.resolve("characters.json").toFile();
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            GsonCharacterStore store = new GsonCharacterStore(file, gson);

            TrackedCharacter main = TrackedCharacter.start("bakerisbeter", fixtureStats(), 1000L);
            TrackedCharacter alt = TrackedCharacter.start("Alt Char", maxedStats(), 2000L);
            check(store.save(Arrays.asList(main, alt)), "store save");

            List<TrackedCharacter> loaded = new GsonCharacterStore(file, gson).load();
            check(loaded.size() == 2, "two characters round trip");
            check(main.equals(loaded.get(0)), "main baseline round trip");
            check(alt.equals(loaded.get(1)), "alt baseline round trip");
            check(loaded.get(0).baselineLevel(Skill.RUNECRAFT) == 55, "baseline level stored");
            check(loaded.get(0).baselineXp(Skill.RUNECRAFT) == 180_955L, "baseline XP stored");
            check(loaded.get(0).baselineTotalLevel() == 1771, "baseline total level");
            check(loaded.get(0).firstSeenAtMillis() == 1000L, "first seen stored");

            // Corrupt store is quarantined.
            File corrupt = dir.resolve("corrupt.json").toFile();
            Files.write(corrupt.toPath(), "{not valid json".getBytes(StandardCharsets.UTF_8));
            check(new GsonCharacterStore(corrupt, gson).load().isEmpty(), "corrupt store returns empty");
            check(!corrupt.exists(), "corrupt store quarantined");
            File[] quarantined = dir.toFile().listFiles((d, n) -> n.startsWith("corrupt.json.corrupt-"));
            check(quarantined != null && quarantined.length == 1, "quarantine file exists");

            // Missing baselineXp falls back to the level's minimum XP; invalid levels skip the character.
            File partial = dir.resolve("partial.json").toFile();
            String json = "{\"schemaVersion\":2,\"characters\":[{\"name\":\"NoXpChar\","
                    + "\"firstSeenAt\":5,\"lastSeenAt\":6,\"baselineLevels\":{" + baselineLevelsJson(50) + "}},"
                    + "{\"name\":\"BadChar\",\"baselineLevels\":{\"ATTACK\":0}}]}";
            Files.write(partial.toPath(), json.getBytes(StandardCharsets.UTF_8));
            List<TrackedCharacter> partialLoaded = new GsonCharacterStore(partial, gson).load();
            check(partialLoaded.size() == 1, "invalid character skipped");
            check("NoXpChar".equals(partialLoaded.get(0).name()), "valid character kept");
            check(partialLoaded.get(0).baselineXp(Skill.ATTACK) == XpTable.xpForLevel(50),
                    "missing baseline XP falls back to minimum for level");
            passed++;
            System.out.println("  GsonCharacterStore round trip/quarantine OK");
        } finally {
            deleteTree(dir);
        }
    }

    private static void testCharacterTracker() throws Exception {
        Path dir = Files.createTempDirectory("qcp-tracker-test");
        try {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            File file = dir.resolve("characters.json").toFile();
            CharacterTracker tracker = new CharacterTracker(new GsonCharacterStore(file, gson));
            check(tracker.trackedCount() == 0, "empty tracker");
            check(tracker.find("bakerisbeter") == null, "unknown character");

            PlayerStats firstStats = fixtureStats();
            TrackedCharacter created = tracker.ensure("bakerisbeter", firstStats, 1000L);
            check(tracker.trackedCount() == 1, "one tracked character");
            check(created.firstSeenAtMillis() == 1000L && created.lastSeenAtMillis() == 1000L, "timestamps");
            check(created.baselineLevel(Skill.AGILITY) == 62, "baseline level from first snapshot");
            check(tracker.find("BAKERISBETER") != null, "lookup is case-insensitive");
            check(tracker.find("BAKERISBETER").equals(created), "same character found by different case");

            // A later snapshot with higher levels returns the same baseline (does not reset progress).
            PlayerStats later = withSkill(firstStats, Skill.AGILITY, 65, XpTable.xpForLevel(65));
            TrackedCharacter again = tracker.ensure("BakerIsBeter", later, 5000L);
            check(again.name().equals("BakerIsBeter"), "display name refreshed");
            check(again.baselineLevel(Skill.AGILITY) == 62, "baseline level is untouched by later levels");
            check(again.firstSeenAtMillis() == 1000L, "first seen unchanged");
            check(again.lastSeenAtMillis() == 5000L, "last seen refreshed");

            // New character gets its own baseline.
            TrackedCharacter second = tracker.ensure("Zezima", maxedStats(), 6000L);
            check(second.baselineLevel(Skill.ATTACK) == 99, "second character baseline");
            check(tracker.trackedCount() == 2, "two tracked characters");

            // Persisted and reloaded.
            CharacterTracker reloaded = new CharacterTracker(new GsonCharacterStore(file, gson));
            check(reloaded.trackedCount() == 2, "reloaded two tracked characters");
            check(reloaded.find("bakerisbeter").baselineLevel(Skill.AGILITY) == 62, "reloaded baseline");
            check(reloaded.ensure("BakerIsBeter", later, 7000L).equals(again), "existing record reused without reset");
            passed++;
            System.out.println("  CharacterTracker auto-baseline OK");
        } finally {
            deleteTree(dir);
        }
    }

    // ------------------------------------------------------------------
    // Live progress + milestones
    // ------------------------------------------------------------------

    private static void testLivePlanAtBaseline() throws Exception {
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        PlayerStats stats = fixtureStats();
        TrackedCharacter character = TrackedCharacter.start("bakerisbeter", stats, 1000L);
        CharacterSnapshot snapshot = new CharacterSnapshot("bakerisbeter", stats, 150);
        LivePlan plan = LivePlan.build(character, snapshot, planner, requirements);

        check(plan.initialLevelsNeeded() == 65, "initial levels needed");
        check(plan.levelsGained() == 0, "no levels gained yet");
        check(plan.percent() == 0, "0 percent at start");
        check(plan.progressFraction() == 0.0, "0 fraction at start");
        check(plan.levelsRemaining() == 65, "65 levels remaining");
        check(plan.questPlan().remainingSkillCount() == 10, "10 goals");
        check(!plan.allSkillTargetsMet(), "targets not met");
        check(plan.questPlan().completedExtraCount() == 2, "QP 150 not met yet");

        List<LiveMilestone> runecraft = plan.milestonesFor(Skill.RUNECRAFT);
        check(runecraft.size() == 5, "Runecraft milestones 56..60");
        check(runecraft.get(0).level() == 56 && !runecraft.get(0).checked(), "first milestone unchecked");
        check(runecraft.get(0).xpRequired() == 3_085L, "first milestone XP from baseline XP");
        check(runecraft.get(4).level() == 60, "last milestone level");
        check(plan.totalMilestones(Skill.RUNECRAFT) == 5 && plan.checkedMilestones(Skill.RUNECRAFT) == 0,
                "Runecraft step counts");
        check(plan.progressFor(Skill.RUNECRAFT) == 0.0, "Runecraft step progress");
        LiveMilestone next = plan.firstUncheckedMilestone(Skill.RUNECRAFT);
        check(next != null && next.level() == 56 && next.xpRequired() == 3_085L, "next unchecked milestone");

        int allSteps = 0;
        for (SkillGoal goal : plan.questPlan().goals()) {
            allSteps += plan.totalMilestones(goal.skill());
        }
        check(allSteps == 65, "65 baseline-to-target milestones in total");
        passed++;
        System.out.println("  LivePlan at baseline OK: 0/65 levels, 0%, 65 auto milestones");
    }

    private static void testLivePlanCountsNextLevels() throws Exception {
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        PlayerStats baselineStats = fixtureStats();
        TrackedCharacter character = TrackedCharacter.start("bakerisbeter", baselineStats, 1000L);

        long agilityXp = XpTable.xpForLevel(63) + 1_234L;
        long runecraftXp = XpTable.xpForLevel(57) + 500L;
        PlayerStats after = withSkills(baselineStats,
                Skill.AGILITY, 63, agilityXp,
                Skill.RUNECRAFT, 57, runecraftXp);
        CharacterSnapshot snapshot = new CharacterSnapshot("bakerisbeter", after, 150);
        LivePlan plan = LivePlan.build(character, snapshot, planner, requirements);

        check(plan.initialLevelsNeeded() == 65, "initial levels needed stays 65");
        check(plan.levelsGained() == 3, "three levels gained count toward progress");
        check(plan.progressFraction() == 3.0 / 65.0, "progress fraction 3/65");
        check(plan.percent() == 5, "5 percent after 3 of 65 levels");
        check(plan.levelsRemaining() == 62, "62 levels remaining now");
        check(plan.questPlan().remainingSkillCount() == 10, "still 10 goals");

        // Agility 62 -> 63: checklist spans baseline 62 to target 70 (8 steps), first step checked.
        List<LiveMilestone> agility = plan.milestonesFor(Skill.AGILITY);
        check(agility.size() == 8, "Agility baseline-to-target has 8 steps");
        check(agility.get(0).level() == 63 && agility.get(0).checked(), "Agility 63 auto-checked");
        check(agility.get(0).xpRequired() == XpTable.xpForLevel(63) - 340_439L,
                "Agility 63 XP measured from baseline XP");
        check(agility.get(1).level() == 64 && !agility.get(1).checked(), "Agility 64 unchecked");
        check(agility.get(1).xpRequired() == XpTable.xpForLevel(64) - agilityXp,
                "next Agility level XP counts from live XP");
        check(plan.checkedMilestones(Skill.AGILITY) == 1 && plan.totalMilestones(Skill.AGILITY) == 8,
                "Agility 1 of 8 steps");
        check(plan.progressFor(Skill.AGILITY) == 1.0 / 8.0, "Agility card progress 1/8");

        // Runecraft 55 -> 57: two steps checked; next unchecked is 58 from live XP.
        List<LiveMilestone> runecraft = plan.milestonesFor(Skill.RUNECRAFT);
        check(runecraft.size() == 5, "Runecraft still 5 baseline steps");
        check(runecraft.get(0).checked() && runecraft.get(1).checked(), "56 and 57 auto-checked");
        check(!runecraft.get(2).checked(), "58 unchecked");
        check(runecraft.get(2).xpRequired() == XpTable.xpForLevel(58) - runecraftXp,
                "Runecraft 58 XP counts from live XP");
        check(plan.checkedMilestones(Skill.RUNECRAFT) == 2, "Runecraft 2 checked");
        check(plan.progressFor(Skill.RUNECRAFT) == 2.0 / 5.0, "Runecraft card progress 2/5");
        LiveMilestone next = plan.firstUncheckedMilestone(Skill.RUNECRAFT);
        check(next != null && next.level() == 58, "next unchecked is 58");

        // Up-next goal remains Runecraft (lowest XP remaining) with updated live goal numbers.
        SkillGoal firstGoal = plan.questPlan().goals().get(0);
        check(firstGoal.skill() == Skill.RUNECRAFT, "Runecraft still first goal");
        check(firstGoal.currentLevel() == 57 && firstGoal.targetLevel() == 60, "live goal 57 -> 60");
        passed++;
        System.out.println("  LivePlan level-ups OK: +3 levels = 3/65 progress, checklist auto-ticks");
    }

    private static void testLivePlanIgnoresLevelsAboveTarget() throws Exception {
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        PlayerStats baselineStats = fixtureStats();
        TrackedCharacter character = TrackedCharacter.start("bakerisbeter", baselineStats, 1000L);

        // Attack is already above its target (94 vs 50); gaining more Attack levels must not count.
        PlayerStats after = withSkill(baselineStats, Skill.ATTACK, 99, XpTable.xpForLevel(99));
        LivePlan plan = LivePlan.build(character, new CharacterSnapshot("bakerisbeter", after, 150),
                planner, requirements);
        check(plan.initialLevelsNeeded() == 65, "initial needed unchanged");
        check(plan.levelsGained() == 0, "levels above target do not add progress");
        check(plan.percent() == 0, "still 0 percent");

        // Reaching a target caps that skill's contribution at its target.
        PlayerStats capped = withSkill(baselineStats, Skill.RUNECRAFT, 99, XpTable.xpForLevel(99));
        LivePlan cappedPlan = LivePlan.build(character, new CharacterSnapshot("bakerisbeter", capped, 150),
                planner, requirements);
        check(cappedPlan.levelsGained() == 5, "Runecraft contributes at most 5 levels");
        check(cappedPlan.initialLevelsNeeded() == 65, "initial needed still 65");
        passed++;
        System.out.println("  LivePlan caps progress at each skill's target OK");
    }

    private static void testLivePlanAllTargetsMetAtStart() throws Exception {
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        PlayerStats maxed = maxedStats();
        TrackedCharacter character = TrackedCharacter.start("Zezima", maxed, 1000L);
        LivePlan plan = LivePlan.build(character, new CharacterSnapshot("Zezima", maxed, 200),
                planner, requirements);
        check(plan.initialLevelsNeeded() == 0, "nothing needed at start");
        check(plan.percent() == 100, "started at target shows 100 percent");
        check(plan.progressFraction() == 1.0, "full progress fraction");
        check(plan.allSkillTargetsMet(), "all targets met");
        check(plan.questPlan().goals().isEmpty(), "no active goals");
        check(plan.questPlan().completedExtraCount() == 3, "all extras met with 200 QP");
        passed++;
        System.out.println("  LivePlan all-met-at-start OK");
    }

    private static void testLivePlanQuestPointsLive() throws Exception {
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        PlayerStats stats = fixtureStats();
        TrackedCharacter character = TrackedCharacter.start("bakerisbeter", stats, 1000L);
        LivePlan plan = LivePlan.build(character, new CharacterSnapshot("bakerisbeter", stats, 200),
                planner, requirements);
        ExtraRequirement qp = findExtra(plan.questPlan().extras(), QuestCapePlanner.EXTRA_QUEST_POINTS);
        check(qp.status() == ExtraRequirement.Status.MET, "live QP 200 met");
        check("200 QP".equals(qp.currentValue()), "live QP current value");
        check(plan.questPlan().completedExtraCount() == 3, "all extras done");
        passed++;
        System.out.println("  LivePlan live quest points OK");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static ExtraRequirement findExtra(List<ExtraRequirement> extras, String id) {
        for (ExtraRequirement extra : extras) {
            if (extra.id().equals(id)) {
                return extra;
            }
        }
        throw new AssertionError("Missing extra " + id);
    }

    private static String baselineLevelsJson(int level) {
        StringBuilder builder = new StringBuilder();
        for (Skill skill : Skill.values()) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append('"').append(skill.name()).append("\":").append(level);
        }
        return builder.toString();
    }

    private static PlayerStats fixtureStats() throws Exception {
        return new HiscoresParser().parse(readFixture());
    }

    private static String readFixture() throws Exception {
        Path fixture = Path.of("..", "core", "src", "test", "resources", "bakerisbeter_hiscores.txt");
        if (!Files.isRegularFile(fixture)) {
            fixture = Path.of("core", "src", "test", "resources", "bakerisbeter_hiscores.txt");
        }
        return new String(Files.readAllBytes(fixture), StandardCharsets.UTF_8);
    }

    private static PlayerStats withSkill(PlayerStats base, Skill skill, int level, long xp) {
        Map<Skill, SkillStat> map = new EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            map.put(s, base.skill(s));
        }
        map.put(skill, new SkillStat(SkillStat.UNRANKED, level, xp));
        return new PlayerStats(base.overallRank(), base.overallLevel(), base.overallXp(), map);
    }

    private static PlayerStats withSkills(PlayerStats base, Object... skillLevelXp) {
        Map<Skill, SkillStat> map = new EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            map.put(s, base.skill(s));
        }
        for (int i = 0; i < skillLevelXp.length; i += 3) {
            Skill skill = (Skill) skillLevelXp[i];
            int level = (Integer) skillLevelXp[i + 1];
            long xp = (Long) skillLevelXp[i + 2];
            map.put(skill, new SkillStat(SkillStat.UNRANKED, level, xp));
        }
        return new PlayerStats(base.overallRank(), base.overallLevel(), base.overallXp(), map);
    }

    private static PlayerStats maxedStats() {
        PlayerStats.Builder builder = PlayerStats.builder().overall(1, 2277, 300_000_000L);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 99, XpTable.xpForLevel(99));
        }
        return builder.build();
    }

    private static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static void deleteTree(Path dir) throws Exception {
        if (!Files.exists(dir)) {
            return;
        }
        List<Path> paths = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Collections.reverseOrder()).forEach(paths::add);
        }
        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
    }
}
