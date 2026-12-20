package net.runelite.questcapeplanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.HiscoresParser;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.requirements.TrainingOption;
import com.questcape.core.xp.XpTable;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.questcapeplanner.data.GsonProfileStore;
import net.runelite.questcapeplanner.data.HiscoresClient;
import net.runelite.questcapeplanner.data.HiscoresLookupException;
import net.runelite.questcapeplanner.data.HttpHiscoresClient;
import net.runelite.questcapeplanner.data.Profile;
import net.runelite.questcapeplanner.data.ProfileRepository;
import net.runelite.questcapeplanner.data.ProfileStore;
import net.runelite.questcapeplanner.data.StoreData;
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
import java.util.List;
import java.util.stream.Stream;

/**
 * Standalone self-test for the RuneLite plugin's non-UI layers and bundled resources.
 * Run via ./test.sh (optionally with --live for a real highscores lookup).
 */
public final class PluginSelfTest {
    private static final long BAKERISBETER_XP_REMAINING = 3_468_918L;
    private static int passed;

    private PluginSelfTest() {
    }

    public static void main(String[] args) throws Exception {
        boolean live = Arrays.asList(args).contains("--live");

        testFontsAndResources();
        testPluginDescriptor();
        testCorePlannerFromFixture();
        testFormatting();
        testStoreRoundTripAndRecovery();
        testRepositoryLifecycle();
        testRepositoryChecklistAndLookup();
        testBaselineNeverShrinks();
        if (live) {
            testLiveLookup();
        }

        System.out.println("PluginSelfTest: " + passed + " checks passed" + (live ? " (incl. live lookup)" : ""));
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
        // Must never throw even when the host JVM has no native font backend.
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

    private static void testCorePlannerFromFixture() throws Exception {
        String body = readFixture();
        PlayerStats stats = new HiscoresParser().parse(body);
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        QuestCapePlanner planner = new QuestCapePlanner();
        QuestPlan plan = planner.buildPlan(stats, requirements, ChecklistState.empty());

        check(stats.overallLevel() == 1771, "total level");
        check(stats.combatLevel() == 114, "combat level");
        check(plan.remainingSkillCount() == 10, "10 remaining skills");
        check(plan.levelsRemaining() == 65, "65 remaining levels");
        check(plan.xpRemaining() == BAKERISBETER_XP_REMAINING, "XP remaining");
        check(plan.totalMilestones() == 65, "65 milestones");
        check(plan.stages().size() == 3, "3 stages");
        check(plan.firstGoal().skill() == Skill.RUNECRAFT, "Runecraft is first");
        check(plan.nextGoal() != null && plan.nextGoal().skill() == Skill.RUNECRAFT, "Runecraft up next");
        check(plan.firstGoal().firstUncheckedMilestone().xpRequired() == 3_085L, "first milestone XP");
        check(plan.completedExtraCount() == 2, "combat + attack/strength extras met");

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
        System.out.println("  planner/catalog OK: 10 goals, 65 levels, 3,468,918 XP, 3 Construction paths");
    }

    private static void testFormatting() {
        check("3.47M".equals(Format.compactXp(3_468_918L)), "compact XP");
        check("92,787".equals(Format.number(92_787L)), "number format");
        check("42%".equals(Format.percent(0.424)), "percent");
        check("just now".equals(Format.relativeTime(1_000L, 1_500L)), "relative time");
        passed++;
    }

    // ------------------------------------------------------------------
    // Storage / repository
    // ------------------------------------------------------------------

    private static void testStoreRoundTripAndRecovery() throws Exception {
        Path dir = Files.createTempDirectory("qcp-store-test");
        try {
            File file = dir.resolve("profiles.json").toFile();
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            GsonProfileStore store = new GsonProfileStore(file, gson);

            ChecklistState checklist = ChecklistState.empty()
                    .withChecked("AGILITY:63", true)
                    .withChecked("extra:quest_points", true);
            Profile withStats = new Profile("id-1", "Main", "bakerisbeter", fixtureStats(),
                    1000L, 2000L, BAKERISBETER_XP_REMAINING, checklist);
            Profile offline = new Profile("id-2", "Alt", "Other Name", null,
                    3000L, 0L, Profile.UNSET_BASELINE, ChecklistState.empty());
            StoreData data = new StoreData(Arrays.asList(withStats, offline), "id-2");
            check(store.save(data), "store save");

            StoreData loaded = new GsonProfileStore(file, gson).load();
            check("id-2".equals(loaded.activeProfileId()), "active id round trip");
            check(loaded.profiles().size() == 2, "two profiles round trip");
            check(withStats.equals(loaded.profiles().get(0)), "profile with stats round trip");
            check(offline.equals(loaded.profiles().get(1)), "offline profile round trip");
            check(loaded.profiles().get(0).stats().equals(withStats.stats()), "stats round trip");

            // Corrupt file is quarantined and loads as empty.
            File corrupt = dir.resolve("corrupt.json").toFile();
            Files.write(corrupt.toPath(), "{not valid json".getBytes(StandardCharsets.UTF_8));
            StoreData empty = new GsonProfileStore(corrupt, gson).load();
            check(empty.profiles().isEmpty(), "corrupt store returns empty");
            check(!corrupt.exists(), "corrupt store quarantined");
            File[] quarantined = dir.toFile().listFiles((d, n) -> n.startsWith("corrupt.json.corrupt-"));
            check(quarantined != null && quarantined.length == 1, "quarantine file exists");

            // Invalid stats are dropped but identity + checklist survive.
            File invalidStats = dir.resolve("invalid-stats.json").toFile();
            String json = "{\"schemaVersion\":1,\"activeProfileId\":\"id-1\",\"profiles\":[{"
                    + "\"id\":\"id-1\",\"name\":\"Main\",\"username\":\"bakerisbeter\","
                    + "\"createdAt\":1,\"lastSyncedAt\":2,\"baselineXpRemaining\":5,"
                    + "\"checklist\":[\"AGILITY:63\"],\"stats\":{\"overallRank\":1,"
                    + "\"overallLevel\":10,\"overallXp\":50,\"skills\":{}}}]}";
            Files.write(invalidStats.toPath(), json.getBytes(StandardCharsets.UTF_8));
            StoreData partial = new GsonProfileStore(invalidStats, gson).load();
            check(partial.profiles().size() == 1, "profile kept without stats");
            check(!partial.profiles().get(0).hasStats(), "invalid stats dropped");
            check(partial.profiles().get(0).checklist().isChecked("AGILITY:63"), "checklist kept");
            passed++;
            System.out.println("  GsonProfileStore round trip/quarantine OK");
        } finally {
            deleteTree(dir);
        }
    }

    private static void testRepositoryLifecycle() throws Exception {
        Path dir = Files.createTempDirectory("qcp-repo-test");
        try {
            QuestCapeRequirements requirements = QuestCapeCatalog.get();
            QuestCapePlanner planner = new QuestCapePlanner();
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            File file = dir.resolve("profiles.json").toFile();
            ProfileRepository repo = new ProfileRepository(new GsonProfileStore(file, gson), planner, requirements);

            Profile main = repo.createProfile(" Main ", "bakerisbeter", fixtureStats(), 1000L);
            check("Main".equals(main.name()), "trimmed profile name");
            check(BAKERISBETER_XP_REMAINING == main.baselineXpRemaining(), "baseline computed");
            check(main.id().equals(repo.getActiveProfileId()), "first profile active");

            Profile alt = repo.createProfile("Alt", "Other Name", null, 2000L);
            check(!alt.hasStats() && alt.baselineXpRemaining() == Profile.UNSET_BASELINE, "offline profile");
            repo.setActiveProfile(alt.id());
            check(alt.id().equals(repo.getActiveProfileId()), "active switch");

            ProfileRepository reloaded = new ProfileRepository(new GsonProfileStore(file, gson), planner, requirements);
            check(reloaded.getProfiles().size() == 2, "reloaded profiles");
            check(alt.id().equals(reloaded.getActiveProfileId()), "reloaded active profile");

            check(repo.deleteProfile(alt.id()), "delete active");
            check(main.id().equals(repo.getActiveProfileId()), "active falls back");
            check(repo.updateIdentity(main.id(), "Renamed", "BAKERISBETER") != null, "rename");
            check(repo.getProfile(main.id()).checklist().isEmpty(), "rename keeps checklist");

            Profile replaced = repo.replaceCharacter(main.id(), "New Main", "Zezima", null, 3000L);
            check(replaced != null && "Zezima".equals(replaced.username()), "replace character");
            check(!replaced.hasStats() && replaced.createdAtMillis() == 1000L, "replace resets stats, keeps id/created");
            passed++;
            System.out.println("  ProfileRepository lifecycle OK");
        } finally {
            deleteTree(dir);
        }
    }

    private static void testRepositoryChecklistAndLookup() throws Exception {
        Path dir = Files.createTempDirectory("qcp-repo-checklist-test");
        try {
            QuestCapeRequirements requirements = QuestCapeCatalog.get();
            QuestCapePlanner planner = new QuestCapePlanner();
            Gson gson = new Gson();
            ProfileStore store = new GsonProfileStore(dir.resolve("profiles.json").toFile(), gson);
            ProfileRepository repo = new ProfileRepository(store, planner, requirements);
            PlayerStats base = fixtureStats();
            Profile profile = repo.createProfile("Main", "bakerisbeter", base, 1000L);

            repo.setChecklistItem(profile.id(), "AGILITY:63", true);
            repo.setChecklistItem(profile.id(), "AGILITY:64", true);
            repo.setChecklistItem(profile.id(), "AGILITY:67", true);
            repo.setChecklistItem(profile.id(), "RUNECRAFT:56", true);
            repo.setChecklistItem(profile.id(), "extra:quest_points", true);

            QuestPlan before = planner.buildPlan(repo.getProfile(profile.id()).stats(), requirements,
                    repo.getProfile(profile.id()).checklist());
            check(before.checkedMilestones() == 4, "manual ticks before sync");
            check(planner.buildPlan(base, requirements, repo.getProfile(profile.id()).checklist())
                    .nextGoal().skill() == Skill.RUNECRAFT, "Runecraft still next");

            long newAgilityXp = XpTable.xpForLevel(64) + 1000L;
            PlayerStats afterAgility = withSkill(base, Skill.AGILITY, 64, newAgilityXp);
            Profile synced = repo.recordLookup(profile.id(), afterAgility, 5000L);
            check(synced != null && synced.lastSyncedAtMillis() == 5000L, "sync time");
            check(synced.baselineXpRemaining() == BAKERISBETER_XP_REMAINING, "baseline kept");
            check(!synced.checklist().isChecked("AGILITY:63"), "confirmed tick pruned");
            check(!synced.checklist().isChecked("AGILITY:64"), "confirmed tick pruned 2");
            check(synced.checklist().isChecked("AGILITY:67"), "future tick kept");
            check(synced.checklist().isChecked("RUNECRAFT:56"), "other skill tick kept");
            check(synced.checklist().isChecked("extra:quest_points"), "extra kept");
            check(planner.xpRemaining(synced.stats(), requirements)
                    == BAKERISBETER_XP_REMAINING - (newAgilityXp - 340_439L), "xp remaining math");

            Profile maxed = repo.recordLookup(profile.id(), maxedStats(), 6000L);
            check(maxed != null && planner.xpRemaining(maxed.stats(), requirements) == 0L, "maxed plan");
            check(maxed.checklist().isChecked("extra:quest_points"), "extra survives maxed prune");
            check(!maxed.checklist().isChecked("RUNECRAFT:56"), "milestone pruned after maxed");
            passed++;
            System.out.println("  checklist toggles + highscores pruning OK");
        } finally {
            deleteTree(dir);
        }
    }

    private static void testBaselineNeverShrinks() throws Exception {
        Path dir = Files.createTempDirectory("qcp-repo-baseline-test");
        try {
            QuestCapeRequirements requirements = QuestCapeCatalog.get();
            QuestCapePlanner planner = new QuestCapePlanner();
            ProfileRepository repo = new ProfileRepository(
                    new GsonProfileStore(dir.resolve("profiles.json").toFile(), new Gson()), planner, requirements);
            Profile profile = repo.createProfile("Main", "bakerisbeter", fixtureStats(), 1L);

            PlayerStats.Builder builder = PlayerStats.builder().overall(100, 1200, 0L);
            long xp50 = XpTable.xpForLevel(50);
            for (Skill skill : Skill.values()) {
                builder.skill(skill, 50, xp50);
            }
            PlayerStats lower = builder.build();
            long lowerRemaining = planner.xpRemaining(lower, requirements);
            check(lowerRemaining > BAKERISBETER_XP_REMAINING, "fixture account needs more XP");

            Profile lowered = repo.recordLookup(profile.id(), lower, 2L);
            check(lowered.baselineXpRemaining() == lowerRemaining, "baseline expands to current gap");
            Profile restored = repo.recordLookup(profile.id(), fixtureStats(), 3L);
            check(restored.baselineXpRemaining() == lowerRemaining, "baseline never shrinks");
            passed++;
            System.out.println("  baseline monotonicity OK");
        } finally {
            deleteTree(dir);
        }
    }

    private static void testLiveLookup() throws Exception {
        HiscoresClient client = new HttpHiscoresClient();
        PlayerStats stats;
        try {
            stats = client.fetch("bakerisbeter");
        } catch (HiscoresLookupException e) {
            if (e.reason() == HiscoresLookupException.Reason.SERVER
                    || e.reason() == HiscoresLookupException.Reason.NETWORK
                    || e.reason() == HiscoresLookupException.Reason.REJECTED) {
                System.out.println("  live lookup skipped (Jagex endpoint unavailable: " + e.getMessage() + ")");
                return;
            }
            throw e;
        }
        // Live data moves as the player trains, so assert structural invariants rather than snapshot values.
        check(stats.skills().size() == Skill.COUNT, "live feed has all 24 skills");
        check(stats.totalLevel() == stats.overallLevel(), "live overall level matches skills");
        check(stats.overallLevel() >= 1771, "live total level should not drop below the Dec 19 snapshot");
        check(stats.overallXp() > 50_000_000L, "live overall XP sanity");
        check(stats.combatLevel() >= 100, "live combat level sanity");
        QuestPlan plan = new QuestCapePlanner().buildPlan(stats, QuestCapeCatalog.get(), ChecklistState.empty());
        check(plan.remainingSkillCount() > 0, "bakerisbeter still has goals");
        check(plan.levelsRemaining() == plan.totalMilestones(), "one milestone per remaining level");
        check(plan.xpRemaining() > 0L, "live XP gap positive");
        check(plan.stages().size() >= 1, "live plan has stages");

        // Error mapping from the real endpoint.
        try {
            client.fetch("zzzzzzzzzzzzzzzzzzzzzz");
            throw new AssertionError("expected invalid-name rejection");
        } catch (HiscoresLookupException e) {
            check(e.reason() == HiscoresLookupException.Reason.REJECTED, "invalid name rejected");
        }
        try {
            client.fetch("notarealrsn1234567890");
            throw new AssertionError("expected rejection");
        } catch (HiscoresLookupException e) {
            check(e.reason() == HiscoresLookupException.Reason.REJECTED, "overlong/unknown name rejected");
        }
        try {
            client.fetch("Zez1ma_not_real_x");
            throw new AssertionError("expected rejection");
        } catch (HiscoresLookupException e) {
            check(e.reason() == HiscoresLookupException.Reason.REJECTED, "invalid chars rejected");
        }
        // A syntactically valid but absent name maps HTTP 404 to NOT_FOUND.
        try {
            client.fetch("NoSuchPlayr");
            throw new AssertionError("expected not-found for an absent player");
        } catch (HiscoresLookupException e) {
            if (e.reason() == HiscoresLookupException.Reason.SERVER
                    || e.reason() == HiscoresLookupException.Reason.NETWORK) {
                System.out.println("  404 mapping check skipped (Jagex endpoint flaked: " + e.getMessage() + ")");
                passed++;
                return;
            }
            check(e.reason() == HiscoresLookupException.Reason.NOT_FOUND,
                    "404 maps to NOT_FOUND (was " + e.reason() + ")");
        }
        passed++;
        System.out.println("  live highscores lookup OK: bakerisbeter " + stats.overallLevel()
                + " total, " + plan.remainingSkillCount() + " goals, " + plan.xpRemaining() + " XP to go");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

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
        java.util.Map<Skill, com.questcape.core.model.SkillStat> map = new java.util.EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            map.put(s, base.skill(s));
        }
        map.put(skill, new com.questcape.core.model.SkillStat(-1, level, xp));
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
