package com.questcape.planner.data;

import android.util.Log;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned JSON file store for profiles, stats and checklists. Writes go to a
 * sibling temp file and are renamed over the real file; corrupt files are
 * quarantined instead of crashing the app.
 */
public final class JsonProfileStore implements ProfileStore {
    private static final String TAG = "JsonProfileStore";
    private static final int SCHEMA_VERSION = 1;

    private static final String KEY_SCHEMA = "schemaVersion";
    private static final String KEY_ACTIVE = "activeProfileId";
    private static final String KEY_PROFILES = "profiles";

    private final File file;

    public JsonProfileStore(File file) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        this.file = file;
    }

    @Override
    public StoreData load() {
        if (!file.exists()) {
            return StoreData.empty();
        }
        if (!file.isFile() || file.length() == 0L) {
            quarantine("empty or non-file store");
            return StoreData.empty();
        }

        final String text;
        try {
            text = readFile(file);
        } catch (IOException e) {
            Log.e(TAG, "Unable to read profile store", e);
            return StoreData.empty();
        }

        try {
            JSONObject root = new JSONObject(text);
            int schema = root.optInt(KEY_SCHEMA, 1);
            if (schema > SCHEMA_VERSION) {
                Log.w(TAG, "Profile store schema " + schema + " is newer than supported "
                        + SCHEMA_VERSION + "; loading known fields");
            }

            String activeId = null;
            Object activeValue = root.opt(KEY_ACTIVE);
            if (activeValue instanceof String && !((String) activeValue).isEmpty()) {
                activeId = (String) activeValue;
            }

            Map<String, Profile> byId = new LinkedHashMap<>();
            JSONArray profilesArray = root.optJSONArray(KEY_PROFILES);
            if (profilesArray != null) {
                for (int i = 0; i < profilesArray.length(); i++) {
                    JSONObject profileObject = profilesArray.optJSONObject(i);
                    if (profileObject == null) {
                        continue;
                    }
                    Profile profile = parseProfile(profileObject);
                    if (profile == null) {
                        continue;
                    }
                    if (byId.containsKey(profile.id())) {
                        Log.w(TAG, "Skipping duplicate profile id " + profile.id());
                        continue;
                    }
                    byId.put(profile.id(), profile);
                }
            }
            return new StoreData(new ArrayList<>(byId.values()), activeId);
        } catch (JSONException e) {
            Log.e(TAG, "Corrupt profile store; quarantining file", e);
            quarantine("corrupt json");
            return StoreData.empty();
        }
    }

    @Override
    public boolean save(StoreData data) {
        if (data == null) {
            return false;
        }
        try {
            JSONObject root = new JSONObject();
            root.put(KEY_SCHEMA, SCHEMA_VERSION);
            if (data.activeProfileId() == null) {
                root.put(KEY_ACTIVE, JSONObject.NULL);
            } else {
                root.put(KEY_ACTIVE, data.activeProfileId());
            }
            JSONArray profilesArray = new JSONArray();
            for (Profile profile : data.profiles()) {
                profilesArray.put(serializeProfile(profile));
            }
            root.put(KEY_PROFILES, profilesArray);
            byte[] bytes = root.toString(2).getBytes(StandardCharsets.UTF_8);
            return writeAtomically(bytes);
        } catch (JSONException e) {
            Log.e(TAG, "Unable to serialize profiles", e);
            return false;
        }
    }

    private Profile parseProfile(JSONObject object) {
        try {
            String id = object.getString("id");
            String name = object.getString("name");
            String username = object.getString("username");
            if (id.isEmpty() || name.trim().isEmpty() || !RuneScapeName.isValid(username)) {
                Log.w(TAG, "Skipping profile with invalid identity fields: " + id);
                return null;
            }
            long createdAt = object.optLong("createdAt", 0L);
            long lastSyncedAt = object.optLong("lastSyncedAt", 0L);
            long baseline = object.optLong("baselineXpRemaining", Profile.UNSET_BASELINE);

            PlayerStats stats = null;
            JSONObject statsObject = object.optJSONObject("stats");
            if (statsObject != null) {
                stats = parseStats(statsObject);
                if (stats == null) {
                    Log.w(TAG, "Stored stats for profile " + id + " are invalid; keeping profile without stats");
                }
            }

            List<String> keys = new ArrayList<>();
            JSONArray checklistArray = object.optJSONArray("checklist");
            if (checklistArray != null) {
                for (int i = 0; i < checklistArray.length(); i++) {
                    String key = checklistArray.optString(i, null);
                    if (key != null && !key.isEmpty()) {
                        keys.add(key);
                    }
                }
            }
            ChecklistState checklist = ChecklistState.of(keys);

            if (stats == null) {
                lastSyncedAt = 0L;
                baseline = Profile.UNSET_BASELINE;
            }
            return new Profile(id, name, username, stats, createdAt, lastSyncedAt, baseline, checklist);
        } catch (JSONException | IllegalArgumentException e) {
            Log.w(TAG, "Skipping invalid profile entry", e);
            return null;
        }
    }

    private PlayerStats parseStats(JSONObject object) {
        JSONObject skillsObject = object.optJSONObject("skills");
        if (skillsObject == null) {
            return null;
        }
        Map<Skill, SkillStat> skills = new EnumMap<>(Skill.class);
        try {
            for (Skill skill : Skill.values()) {
                JSONArray row = skillsObject.optJSONArray(skill.name());
                if (row == null || row.length() != 3) {
                    return null;
                }
                skills.put(skill, new SkillStat(row.getInt(0), row.getInt(1), row.getLong(2)));
            }
            return new PlayerStats(
                    object.optInt("overallRank", SkillStat.UNRANKED),
                    object.getInt("overallLevel"),
                    object.getLong("overallXp"),
                    skills);
        } catch (JSONException | IllegalArgumentException e) {
            Log.w(TAG, "Invalid stats entry: " + e.getMessage());
            return null;
        }
    }

    private static JSONObject serializeProfile(Profile profile) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", profile.id());
        object.put("name", profile.name());
        object.put("username", profile.username());
        object.put("createdAt", profile.createdAtMillis());
        object.put("lastSyncedAt", profile.lastSyncedAtMillis());
        object.put("baselineXpRemaining", profile.baselineXpRemaining());

        JSONArray checklist = new JSONArray();
        for (String key : profile.checklist().keys()) {
            checklist.put(key);
        }
        object.put("checklist", checklist);

        if (profile.hasStats()) {
            object.put("stats", serializeStats(profile.stats()));
        }
        return object;
    }

    private static JSONObject serializeStats(PlayerStats stats) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("overallRank", stats.overallRank());
        object.put("overallLevel", stats.overallLevel());
        object.put("overallXp", stats.overallXp());

        JSONObject skills = new JSONObject();
        for (Skill skill : Skill.values()) {
            SkillStat stat = stats.skill(skill);
            JSONArray row = new JSONArray();
            row.put(stat.rank());
            row.put(stat.level());
            row.put(stat.xp());
            skills.put(skill.name(), row);
        }
        object.put("skills", skills);
        return object;
    }

    private boolean writeAtomically(byte[] bytes) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            Log.e(TAG, "Unable to create directory " + parent);
            return false;
        }
        File temp = new File(parent, file.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(bytes);
            out.flush();
            try {
                out.getFD().sync();
            } catch (IOException ignored) {
                // Best effort only; not all filesystems support fsync on app files.
            }
        } catch (IOException e) {
            Log.e(TAG, "Unable to write temporary profile store", e);
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return false;
        }

        if (temp.renameTo(file)) {
            return true;
        }
        // Some filesystems refuse to rename over an existing file: remove and retry.
        if (file.exists() && !file.delete()) {
            Log.w(TAG, "Unable to replace existing profile store");
        }
        if (temp.renameTo(file)) {
            return true;
        }
        // Last resort: direct write so progress isn't lost.
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
            out.flush();
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Unable to write profile store", e);
            return false;
        }
    }

    private void quarantine(String reason) {
        File parent = file.getParentFile();
        File destination = new File(parent, file.getName() + ".corrupt-" + System.currentTimeMillis());
        if (file.exists() && file.renameTo(destination)) {
            Log.w(TAG, "Quarantined profile store (" + reason + ") to " + destination.getName());
        } else {
            Log.w(TAG, "Unable to quarantine profile store (" + reason + ")");
        }
    }

    private static String readFile(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
}
