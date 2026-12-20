package com.questcape.planner.data;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.planner.TestProfiles;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class JsonProfileStoreTest {
    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void saveAndLoadRoundTripPreservesEverything() throws Exception {
        File file = new File(temp.getRoot(), "profiles.json");
        JsonProfileStore store = new JsonProfileStore(file);

        ChecklistState checklist = ChecklistState.empty()
                .withChecked(ChecklistState.milestoneKey(com.questcape.core.model.Skill.AGILITY, 63), true)
                .withChecked(ChecklistState.extraKey("quest_points"), true);
        PlayerStats stats = TestProfiles.bakerisbeterStats();
        Profile withStats = new Profile("id-1", "Main", "bakerisbeter", stats,
                1000L, 2000L, 3_468_918L, checklist);
        Profile offline = new Profile("id-2", "Alt", "Other Name", null,
                3000L, 0L, Profile.UNSET_BASELINE, ChecklistState.empty());
        StoreData data = new StoreData(Arrays.asList(withStats, offline), "id-2");

        assertTrue(store.save(data));
        assertTrue(file.isFile());

        StoreData loaded = new JsonProfileStore(file).load();
        assertEquals("id-2", loaded.activeProfileId());
        assertEquals(2, loaded.profiles().size());
        assertEquals(withStats, loaded.profiles().get(0));
        assertEquals(offline, loaded.profiles().get(1));
        assertEquals(stats, loaded.profiles().get(0).stats());
        assertTrue(loaded.profiles().get(0).checklist().isChecked("AGILITY:63"));
        assertTrue(loaded.profiles().get(0).checklist().isChecked("extra:quest_points"));
    }

    @Test
    public void saveOverwritesExistingFileAndHandlesEmptyState() throws Exception {
        File file = new File(temp.getRoot(), "profiles.json");
        JsonProfileStore store = new JsonProfileStore(file);
        Profile first = new Profile("id-1", "Main", "bakerisbeter", TestProfiles.bakerisbeterStats(),
                1L, 2L, 3_468_918L, ChecklistState.empty());
        assertTrue(store.save(new StoreData(Collections.singletonList(first), "id-1")));
        assertTrue(store.save(new StoreData(Collections.<Profile>emptyList(), null)));

        StoreData loaded = store.load();
        assertTrue(loaded.profiles().isEmpty());
        assertNull(loaded.activeProfileId());
    }

    @Test
    public void missingFileLoadsEmpty() throws Exception {
        JsonProfileStore store = new JsonProfileStore(new File(temp.getRoot(), "does-not-exist.json"));
        StoreData data = store.load();
        assertTrue(data.profiles().isEmpty());
        assertNull(data.activeProfileId());
    }

    @Test
    public void corruptJsonIsQuarantined() throws Exception {
        File file = new File(temp.getRoot(), "profiles.json");
        Files.write(file.toPath(), "{ this is not valid json".getBytes(StandardCharsets.UTF_8));

        StoreData data = new JsonProfileStore(file).load();
        assertTrue(data.profiles().isEmpty());
        assertFalse(file.exists());
        File[] quarantined = temp.getRoot().listFiles((dir, name) -> name.startsWith("profiles.json.corrupt-"));
        assertNotNull(quarantined);
        assertEquals(1, quarantined.length);
    }

    @Test
    public void invalidStatsDropStatsButKeepIdentityAndChecklist() throws Exception {
        File file = temp.newFile("profiles.json");
        JSONObject root = new JSONObject();
        root.put("schemaVersion", 1);
        root.put("activeProfileId", "id-1");
        JSONObject profile = new JSONObject();
        profile.put("id", "id-1");
        profile.put("name", "Main");
        profile.put("username", "bakerisbeter");
        profile.put("createdAt", 1000L);
        profile.put("lastSyncedAt", 2000L);
        profile.put("baselineXpRemaining", 3_468_918L);
        profile.put("checklist", new JSONArray(Collections.singletonList("AGILITY:63")));
        JSONObject stats = new JSONObject();
        stats.put("overallRank", 1);
        stats.put("overallLevel", 1771);
        stats.put("overallXp", 54828082L);
        stats.put("skills", new JSONObject()); // missing all skills
        profile.put("stats", stats);
        root.put("profiles", new JSONArray(Collections.singletonList(profile)));
        Files.write(file.toPath(), root.toString().getBytes(StandardCharsets.UTF_8));

        StoreData data = new JsonProfileStore(file).load();
        assertEquals(1, data.profiles().size());
        Profile loaded = data.profiles().get(0);
        assertEquals("Main", loaded.name());
        assertFalse(loaded.hasStats());
        assertEquals(0L, loaded.lastSyncedAtMillis());
        assertEquals(Profile.UNSET_BASELINE, loaded.baselineXpRemaining());
        assertTrue(loaded.checklist().isChecked("AGILITY:63"));
    }

    @Test
    public void invalidAndDuplicateProfileEntriesAreSkipped() throws Exception {
        File file = temp.newFile("profiles.json");
        PlayerStats stats = TestProfiles.bakerisbeterStats();
        JSONObject valid = profileJson("id-1", "Main", "bakerisbeter", stats);
        JSONObject duplicate = profileJson("id-1", "Duplicate", "someone", stats);
        JSONObject missingName = profileJson("id-2", "", "someone", stats);
        JSONObject badUsername = profileJson("id-3", "Bad", "<script>", stats);

        JSONObject root = new JSONObject();
        root.put("schemaVersion", 1);
        root.put("activeProfileId", "id-1");
        JSONArray profiles = new JSONArray();
        profiles.put(valid);
        profiles.put(duplicate);
        profiles.put(missingName);
        profiles.put(badUsername);
        root.put("profiles", profiles);
        Files.write(file.toPath(), root.toString().getBytes(StandardCharsets.UTF_8));

        StoreData data = new JsonProfileStore(file).load();
        assertEquals(1, data.profiles().size());
        assertEquals("id-1", data.profiles().get(0).id());
        assertEquals("Main", data.profiles().get(0).name());
    }

    private static JSONObject profileJson(String id, String name, String username, PlayerStats stats)
            throws Exception {
        JSONObject profile = new JSONObject();
        profile.put("id", id);
        profile.put("name", name);
        profile.put("username", username);
        profile.put("createdAt", 1000L);
        profile.put("lastSyncedAt", 2000L);
        profile.put("baselineXpRemaining", 3_468_918L);
        profile.put("checklist", new JSONArray());
        JSONObject statsObject = new JSONObject();
        statsObject.put("overallRank", stats.overallRank());
        statsObject.put("overallLevel", stats.overallLevel());
        statsObject.put("overallXp", stats.overallXp());
        JSONObject skills = new JSONObject();
        for (com.questcape.core.model.Skill skill : com.questcape.core.model.Skill.values()) {
            JSONArray row = new JSONArray();
            row.put(stats.skill(skill).rank());
            row.put(stats.skill(skill).level());
            row.put(stats.skill(skill).xp());
            skills.put(skill.name(), row);
        }
        statsObject.put("skills", skills);
        profile.put("stats", statsObject);
        return profile;
    }
}
