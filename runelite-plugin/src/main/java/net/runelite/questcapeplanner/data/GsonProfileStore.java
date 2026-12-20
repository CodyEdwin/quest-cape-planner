package net.runelite.questcapeplanner.data;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
 * Versioned JSON store for the RuneLite plugin, written with Gson. Uses the same
 * schema as the Android app's {@code profiles.json}. Writes go to a sibling temp
 * file and are renamed over the real file; corrupt files are quarantined.
 */
public final class GsonProfileStore implements ProfileStore {
    private static final Logger log = LoggerFactory.getLogger(GsonProfileStore.class);
    private static final int SCHEMA_VERSION = 1;

    private final File file;
    private final Gson gson;

    public GsonProfileStore(File file, Gson gson) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        if (gson == null) {
            throw new IllegalArgumentException("gson must not be null");
        }
        this.file = file;
        this.gson = gson;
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
            log.error("Unable to read profile store {}", file, e);
            return StoreData.empty();
        }

        try {
            StoreFile root = gson.fromJson(text, StoreFile.class);
            if (root == null) {
                quarantine("empty json document");
                return StoreData.empty();
            }
            if (root.schemaVersion > SCHEMA_VERSION) {
                log.warn("Profile store schema {} is newer than supported {}; loading known fields",
                        root.schemaVersion, SCHEMA_VERSION);
            }

            Map<String, Profile> byId = new LinkedHashMap<>();
            if (root.profiles != null) {
                for (StoredProfile stored : root.profiles) {
                    Profile profile = toProfile(stored);
                    if (profile == null) {
                        continue;
                    }
                    if (byId.containsKey(profile.id())) {
                        log.warn("Skipping duplicate profile id {}", profile.id());
                        continue;
                    }
                    byId.put(profile.id(), profile);
                }
            }
            String activeId = root.activeProfileId == null || root.activeProfileId.isEmpty()
                    ? null : root.activeProfileId;
            return new StoreData(new ArrayList<>(byId.values()), activeId);
        } catch (JsonParseException | IllegalArgumentException e) {
            log.warn("Corrupt profile store {}; quarantining file ({})", file, e.getMessage());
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
            StoreFile root = new StoreFile();
            root.schemaVersion = SCHEMA_VERSION;
            root.activeProfileId = data.activeProfileId();
            root.profiles = new ArrayList<>();
            for (Profile profile : data.profiles()) {
                root.profiles.add(toStored(profile));
            }
            byte[] bytes = gson.toJson(root).getBytes(StandardCharsets.UTF_8);
            return writeAtomically(bytes);
        } catch (RuntimeException e) {
            log.error("Unable to serialize profiles", e);
            return false;
        }
    }

    private static StoredProfile toStored(Profile profile) {
        StoredProfile stored = new StoredProfile();
        stored.id = profile.id();
        stored.name = profile.name();
        stored.username = profile.username();
        stored.createdAt = profile.createdAtMillis();
        stored.lastSyncedAt = profile.lastSyncedAtMillis();
        stored.baselineXpRemaining = profile.baselineXpRemaining();
        stored.checklist = new ArrayList<>(profile.checklist().keys());
        if (profile.hasStats()) {
            stored.stats = toStoredStats(profile.stats());
        }
        return stored;
    }

    private static StoredStats toStoredStats(PlayerStats stats) {
        StoredStats stored = new StoredStats();
        stored.overallRank = stats.overallRank();
        stored.overallLevel = stats.overallLevel();
        stored.overallXp = stats.overallXp();
        stored.skills = new LinkedHashMap<>();
        for (Skill skill : Skill.values()) {
            SkillStat stat = stats.skill(skill);
            stored.skills.put(skill.name(), new long[]{stat.rank(), stat.level(), stat.xp()});
        }
        return stored;
    }

    private Profile toProfile(StoredProfile stored) {
        if (stored == null) {
            return null;
        }
        try {
            if (stored.id == null || stored.id.isEmpty()
                    || stored.name == null || stored.name.trim().isEmpty()
                    || stored.username == null || !RuneScapeName.isValid(stored.username)) {
                log.warn("Skipping profile with invalid identity fields: {}", stored.id);
                return null;
            }
            PlayerStats stats = toStats(stored.stats);
            ChecklistState checklist = ChecklistState.of(stored.checklist == null
                    ? java.util.Collections.emptyList() : stored.checklist);
            long lastSynced = stats == null ? 0L : stored.lastSyncedAt;
            long baseline = stats == null ? Profile.UNSET_BASELINE : stored.baselineXpRemaining;
            return new Profile(stored.id, stored.name, stored.username, stats,
                    stored.createdAt, lastSynced, baseline, checklist);
        } catch (IllegalArgumentException e) {
            log.warn("Skipping invalid profile entry: {}", e.getMessage());
            return null;
        }
    }

    private PlayerStats toStats(StoredStats stored) {
        if (stored == null || stored.skills == null) {
            return null;
        }
        Map<Skill, SkillStat> skills = new EnumMap<>(Skill.class);
        try {
            for (Skill skill : Skill.values()) {
                long[] row = stored.skills.get(skill.name());
                if (row == null || row.length != 3) {
                    log.warn("Stored stats missing skill {}", skill);
                    return null;
                }
                if (row[0] < Integer.MIN_VALUE || row[0] > Integer.MAX_VALUE
                        || row[1] < Integer.MIN_VALUE || row[1] > Integer.MAX_VALUE) {
                    return null;
                }
                skills.put(skill, new SkillStat((int) row[0], (int) row[1], row[2]));
            }
            return new PlayerStats(stored.overallRank, stored.overallLevel, stored.overallXp, skills);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid stored stats: {}", e.getMessage());
            return null;
        }
    }

    private boolean writeAtomically(byte[] bytes) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            log.error("Unable to create directory {}", parent);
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
            log.error("Unable to write temporary profile store", e);
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return false;
        }

        if (temp.renameTo(file)) {
            return true;
        }
        if (file.exists() && !file.delete()) {
            log.warn("Unable to replace existing profile store {}", file);
        }
        if (temp.renameTo(file)) {
            return true;
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
            out.flush();
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return true;
        } catch (IOException e) {
            log.error("Unable to write profile store {}", file, e);
            return false;
        }
    }

    private void quarantine(String reason) {
        File parent = file.getParentFile();
        File destination = new File(parent, file.getName() + ".corrupt-" + System.currentTimeMillis());
        if (file.exists() && file.renameTo(destination)) {
            log.warn("Quarantined profile store ({}) to {}", reason, destination.getName());
        } else {
            log.warn("Unable to quarantine profile store ({})", reason);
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

    /** Root JSON document. Field names match the Android app's profiles.json. */
    private static final class StoreFile {
        int schemaVersion = SCHEMA_VERSION;
        String activeProfileId;
        List<StoredProfile> profiles = new ArrayList<>();
    }

    private static final class StoredProfile {
        String id;
        String name;
        String username;
        long createdAt;
        long lastSyncedAt;
        long baselineXpRemaining = Profile.UNSET_BASELINE;
        List<String> checklist = new ArrayList<>();
        StoredStats stats;
    }

    private static final class StoredStats {
        int overallRank = SkillStat.UNRANKED;
        int overallLevel;
        long overallXp;
        Map<String, long[]> skills = new LinkedHashMap<>();
    }
}
