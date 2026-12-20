package com.questcape.planner.data;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.PlanProgress;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.xp.XpTable;
import com.questcape.planner.TestProfiles;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ProfileRepositoryTest {
    private static final long BAKERISBETER_XP_REMAINING = 3_468_918L;

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private QuestCapeRequirements requirements;
    private QuestCapePlanner planner;
    private JsonProfileStore store;

    @Before
    public void setUp() throws Exception {
        requirements = QuestCapeCatalog.get();
        planner = new QuestCapePlanner();
        store = new JsonProfileStore(new File(temp.getRoot(), "profiles.json"));
    }

    private ProfileRepository newRepository() {
        return new ProfileRepository(store, planner, requirements);
    }

    @Test
    public void createProfileComputesBaselineAndPersists() {
        ProfileRepository repo = newRepository();
        Profile created = repo.createProfile("  Main  ", " bakerisbeter ", TestProfiles.bakerisbeterStats(), 1000L);

        assertEquals("Main", created.name());
        assertEquals("bakerisbeter", created.username());
        assertTrue(created.hasStats());
        assertEquals(1000L, created.createdAtMillis());
        assertEquals(1000L, created.lastSyncedAtMillis());
        assertEquals(BAKERISBETER_XP_REMAINING, created.baselineXpRemaining());
        assertTrue(created.checklist().isEmpty());
        assertEquals(created.id(), repo.getActiveProfileId());

        ProfileRepository reloaded = newRepository();
        assertEquals(1, reloaded.getProfiles().size());
        assertEquals(created, reloaded.getProfiles().get(0));
        assertEquals(created.id(), reloaded.getActiveProfileId());
    }

    @Test
    public void offlineProfileBuildsBaselineOnFirstLookup() {
        ProfileRepository repo = newRepository();
        Profile created = repo.createProfile("Alt", "NewChar", null, 1000L);
        assertFalse(created.hasStats());
        assertEquals(Profile.UNSET_BASELINE, created.baselineXpRemaining());
        assertEquals(0L, created.lastSyncedAtMillis());

        Profile synced = repo.recordLookup(created.id(), TestProfiles.bakerisbeterStats(), 2000L);
        assertNotNull(synced);
        assertTrue(synced.hasStats());
        assertEquals(2000L, synced.lastSyncedAtMillis());
        assertEquals(BAKERISBETER_XP_REMAINING, synced.baselineXpRemaining());
        assertEquals(1000L, synced.createdAtMillis());

        ProfileRepository reloaded = newRepository();
        assertEquals(synced, reloaded.getProfile(created.id()));
    }

    @Test
    public void multipleProfilesSwitchActiveAndDeleteCleanly() {
        ProfileRepository repo = newRepository();
        Profile main = repo.createProfile("Main", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1L);
        Profile alt = repo.createProfile("Alt", "Other Name", null, 2L);
        assertEquals(main.id(), repo.getActiveProfileId());

        repo.setActiveProfile(alt.id());
        assertEquals(alt.id(), newRepository().getActiveProfileId());

        assertTrue(repo.deleteProfile(alt.id()));
        assertEquals(main.id(), repo.getActiveProfileId());
        assertEquals(1, newRepository().getProfiles().size());

        assertFalse(repo.deleteProfile("missing-id"));
        assertTrue(repo.deleteProfile(main.id()));
        assertNull(repo.getActiveProfileId());
        assertTrue(newRepository().getProfiles().isEmpty());
        assertNull(newRepository().getActiveProfileId());
    }

    @Test
    public void invalidStoredActiveIdFallsBackToFirstProfile() {
        PlayerStats stats = TestProfiles.bakerisbeterStats();
        Profile first = new Profile("id-1", "Main", "bakerisbeter", stats, 1L, 2L,
                BAKERISBETER_XP_REMAINING, ChecklistState.empty());
        Profile second = new Profile("id-2", "Alt", "Other", null, 3L, 0L,
                Profile.UNSET_BASELINE, ChecklistState.empty());
        ProfileStore customStore = new ProfileStore() {
            @Override
            public StoreData load() {
                return new StoreData(Arrays.asList(first, second), "missing-id");
            }

            @Override
            public boolean save(StoreData data) {
                return true;
            }
        };
        ProfileRepository repo = new ProfileRepository(customStore, planner, requirements);
        assertEquals("id-1", repo.getActiveProfileId());
    }

    @Test
    public void checklistTogglesPersistAcrossReloads() {
        ProfileRepository repo = newRepository();
        Profile profile = repo.createProfile("Main", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1000L);

        repo.setChecklistItem(profile.id(), ChecklistState.milestoneKey(Skill.AGILITY, 63), true);
        repo.setChecklistItem(profile.id(), ChecklistState.milestoneKey(Skill.AGILITY, 64), true);
        repo.setChecklistItem(profile.id(), ChecklistState.extraKey(QuestCapePlanner.EXTRA_QUEST_POINTS), true);
        repo.setChecklistItem(profile.id(), ChecklistState.milestoneKey(Skill.RUNECRAFT, 56), true);

        Profile reloaded = newRepository().getProfile(profile.id());
        assertNotNull(reloaded);
        assertEquals(4, reloaded.checklist().keys().size());
        assertTrue(reloaded.checklist().isChecked("AGILITY:63"));
        assertTrue(reloaded.checklist().isChecked("AGILITY:64"));
        assertTrue(reloaded.checklist().isChecked("extra:quest_points"));
        assertTrue(reloaded.checklist().isChecked("RUNECRAFT:56"));

        repo.setChecklistItem(profile.id(), "AGILITY:63", false);
        assertFalse(newRepository().getProfile(profile.id()).checklist().isChecked("AGILITY:63"));
    }

    @Test
    public void recordLookupPrunesConfirmedTicksAndKeepsBaseline() {
        ProfileRepository repo = newRepository();
        Profile profile = repo.createProfile("Main", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1000L);
        repo.setChecklistItem(profile.id(), "AGILITY:63", true);
        repo.setChecklistItem(profile.id(), "AGILITY:64", true);
        repo.setChecklistItem(profile.id(), "AGILITY:67", true);
        repo.setChecklistItem(profile.id(), "RUNECRAFT:56", true);
        repo.setChecklistItem(profile.id(), "extra:quest_points", true);

        long newAgilityXp = XpTable.xpForLevel(64) + 1_000L;
        PlayerStats afterAgility = TestProfiles.withSkill(
                TestProfiles.bakerisbeterStats(), Skill.AGILITY, 64, newAgilityXp);
        Profile synced = repo.recordLookup(profile.id(), afterAgility, 5000L);

        assertNotNull(synced);
        assertEquals(5000L, synced.lastSyncedAtMillis());
        assertEquals(BAKERISBETER_XP_REMAINING, synced.baselineXpRemaining());
        assertFalse(synced.checklist().isChecked("AGILITY:63"));
        assertFalse(synced.checklist().isChecked("AGILITY:64"));
        assertTrue(synced.checklist().isChecked("AGILITY:67"));
        assertTrue(synced.checklist().isChecked("RUNECRAFT:56"));
        assertTrue(synced.checklist().isChecked("extra:quest_points"));

        long remaining = planner.xpRemaining(synced.stats(), requirements);
        long expectedRemaining = BAKERISBETER_XP_REMAINING - (newAgilityXp - 340_439L);
        assertEquals(expectedRemaining, remaining);
        assertTrue(PlanProgress.xpProgress(synced.baselineXpRemaining(), remaining) > 0.0);

        Profile maxed = repo.recordLookup(profile.id(), TestProfiles.maxedStats(), 6000L);
        assertNotNull(maxed);
        assertEquals(0L, planner.xpRemaining(maxed.stats(), requirements));
        assertEquals(BAKERISBETER_XP_REMAINING, maxed.baselineXpRemaining());
        assertTrue(maxed.checklist().isChecked("extra:quest_points"));
        assertFalse(maxed.checklist().isChecked("RUNECRAFT:56"));
        assertEquals(100, PlanProgress.xpPercent(maxed.baselineXpRemaining(), 0L));

        assertEquals(maxed, newRepository().getProfile(profile.id()));
    }

    @Test
    public void baselineNeverShrinksWhenRequirementsRemainingGrow() {
        ProfileRepository repo = newRepository();
        Profile profile = repo.createProfile("Main", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1000L);
        PlayerStats lower = TestProfiles.levelFiftyAccount();
        long lowerRemaining = planner.xpRemaining(lower, requirements);
        assertTrue(lowerRemaining > BAKERISBETER_XP_REMAINING);

        Profile lowered = repo.recordLookup(profile.id(), lower, 2000L);
        assertNotNull(lowered);
        assertEquals(lowerRemaining, lowered.baselineXpRemaining());
        assertEquals(0, PlanProgress.xpPercent(lowered.baselineXpRemaining(), lowerRemaining));

        Profile back = repo.recordLookup(profile.id(), TestProfiles.bakerisbeterStats(), 3000L);
        assertNotNull(back);
        assertEquals(lowerRemaining, back.baselineXpRemaining());
        assertTrue(PlanProgress.xpPercent(back.baselineXpRemaining(), BAKERISBETER_XP_REMAINING) > 0);
    }

    @Test
    public void updateIdentityKeepsPlanWhileReplaceCharacterResetsIt() {
        ProfileRepository repo = newRepository();
        Profile profile = repo.createProfile("Main", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1000L);
        repo.setChecklistItem(profile.id(), "AGILITY:63", true);

        Profile renamed = repo.updateIdentity(profile.id(), "  Renamed  ", "BAKERISBETER");
        assertNotNull(renamed);
        assertEquals("Renamed", renamed.name());
        assertEquals("BAKERISBETER", renamed.username());
        assertEquals(profile.id(), renamed.id());
        assertTrue(renamed.hasStats());
        assertEquals(profile.baselineXpRemaining(), renamed.baselineXpRemaining());
        assertEquals(profile.lastSyncedAtMillis(), renamed.lastSyncedAtMillis());
        assertTrue(renamed.checklist().isChecked("AGILITY:63"));

        Profile replaced = repo.replaceCharacter(profile.id(), "Brand New", "Zezima", null, 9000L);
        assertNotNull(replaced);
        assertEquals("Brand New", replaced.name());
        assertEquals("Zezima", replaced.username());
        assertEquals(profile.createdAtMillis(), replaced.createdAtMillis());
        assertFalse(replaced.hasStats());
        assertEquals(0L, replaced.lastSyncedAtMillis());
        assertEquals(Profile.UNSET_BASELINE, replaced.baselineXpRemaining());
        assertTrue(replaced.checklist().isEmpty());

        Profile replacedWithStats = repo.replaceCharacter(
                profile.id(), "Brand New", "Zezima", TestProfiles.bakerisbeterStats(), 9500L);
        assertNotNull(replacedWithStats);
        assertTrue(replacedWithStats.hasStats());
        assertEquals(9500L, replacedWithStats.lastSyncedAtMillis());
        assertEquals(BAKERISBETER_XP_REMAINING, replacedWithStats.baselineXpRemaining());
        assertEquals(replacedWithStats, newRepository().getProfile(profile.id()));
    }

    @Test
    public void createProfileRejectsInvalidInputs() {
        ProfileRepository repo = newRepository();
        boolean nameRejected = false;
        try {
            repo.createProfile("   ", "bakerisbeter", TestProfiles.bakerisbeterStats(), 1L);
        } catch (IllegalArgumentException e) {
            nameRejected = true;
        }
        assertTrue(nameRejected);

        boolean usernameRejected = false;
        try {
            repo.createProfile("Main", "<script>", TestProfiles.bakerisbeterStats(), 1L);
        } catch (IllegalArgumentException e) {
            usernameRejected = true;
        }
        assertTrue(usernameRejected);
        assertTrue(repo.getProfiles().isEmpty());
    }

    @Test
    public void missingProfileMutationsReturnNullOrNoOp() {
        ProfileRepository repo = newRepository();
        assertNull(repo.getProfile("missing"));
        assertNull(repo.recordLookup("missing", TestProfiles.bakerisbeterStats(), 1L));
        assertNull(repo.setChecklistItem("missing", "AGILITY:63", true));
        assertNull(repo.updateIdentity("missing", "Name", "bakerisbeter"));
        assertNull(repo.replaceCharacter("missing", "Name", "bakerisbeter", null, 1L));
        repo.setActiveProfile("missing");
        assertNull(repo.getActiveProfileId());
        assertTrue(repo.getProfiles().isEmpty());
    }

    @Test
    public void loadRepairsMissingBaselineForStoredStats() {
        PlayerStats stats = TestProfiles.bakerisbeterStats();
        Profile legacy = new Profile("id-1", "Main", "bakerisbeter", stats, 1L, 2L,
                Profile.UNSET_BASELINE, ChecklistState.of(Collections.singletonList("AGILITY:63")));
        ProfileStore legacyStore = new ProfileStore() {
            @Override
            public StoreData load() {
                return new StoreData(Collections.singletonList(legacy), "id-1");
            }

            @Override
            public boolean save(StoreData data) {
                return false;
            }
        };
        ProfileRepository repo = new ProfileRepository(legacyStore, planner, requirements);
        Profile repaired = repo.getProfile("id-1");
        assertNotNull(repaired);
        assertEquals(BAKERISBETER_XP_REMAINING, repaired.baselineXpRemaining());
        assertTrue(repaired.checklist().isChecked("AGILITY:63"));
    }
}
