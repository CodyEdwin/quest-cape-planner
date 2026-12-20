package net.runelite.questcapeplanner.data;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.Skill;
import com.questcape.core.xp.XpTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned JSON store for per-character baselines in
 * {@code ~/.runelite/questcape-planner/characters.json}. Writes go to a sibling temp
 * file and are renamed over the real file; corrupt files are quarantined.
 */
public final class GsonCharacterStore implements CharacterStore {
    private static final Logger log = LoggerFactory.getLogger(GsonCharacterStore.class);
    private static final int SCHEMA_VERSION = 2;

    private final File file;
    private final Gson gson;

    public GsonCharacterStore(File file, Gson gson) {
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
    public List<TrackedCharacter> load() {
        if (!file.exists()) {
            return new ArrayList<>();
        }
        if (!file.isFile() || file.length() == 0L) {
            quarantine("empty or non-file store");
            return new ArrayList<>();
        }

        final String text;
        try {
            text = readFile(file);
        } catch (IOException e) {
            log.error("Unable to read character store {}", file, e);
            return new ArrayList<>();
        }

        try {
            StoreFile root = gson.fromJson(text, StoreFile.class);
            if (root == null) {
                quarantine("empty json document");
                return new ArrayList<>();
            }
            if (root.schemaVersion > SCHEMA_VERSION) {
                log.warn("Character store schema {} is newer than supported {}; loading known fields",
                        root.schemaVersion, SCHEMA_VERSION);
            }
            List<TrackedCharacter> characters = new ArrayList<>();
            if (root.characters != null) {
                for (StoredCharacter stored : root.characters) {
                    TrackedCharacter character = toCharacter(stored);
                    if (character != null) {
                        characters.add(character);
                    }
                }
            }
            return characters;
        } catch (JsonParseException | IllegalArgumentException e) {
            log.warn("Corrupt character store {}; quarantining file ({})", file, e.getMessage());
            quarantine("corrupt json");
            return new ArrayList<>();
        }
    }

    @Override
    public boolean save(Collection<TrackedCharacter> characters) {
        if (characters == null) {
            return false;
        }
        try {
            StoreFile root = new StoreFile();
            root.schemaVersion = SCHEMA_VERSION;
            root.characters = new ArrayList<>();
            for (TrackedCharacter character : characters) {
                root.characters.add(toStored(character));
            }
            byte[] bytes = gson.toJson(root).getBytes(StandardCharsets.UTF_8);
            return writeAtomically(bytes);
        } catch (RuntimeException e) {
            log.error("Unable to serialize characters", e);
            return false;
        }
    }

    private static StoredCharacter toStored(TrackedCharacter character) {
        StoredCharacter stored = new StoredCharacter();
        stored.name = character.name();
        stored.firstSeenAt = character.firstSeenAtMillis();
        stored.lastSeenAt = character.lastSeenAtMillis();
        stored.baselineLevels = new java.util.LinkedHashMap<>();
        stored.baselineXp = new java.util.LinkedHashMap<>();
        for (Skill skill : Skill.values()) {
            stored.baselineLevels.put(skill.name(), character.baselineLevel(skill));
            stored.baselineXp.put(skill.name(), character.baselineXp(skill));
        }
        return stored;
    }

    private TrackedCharacter toCharacter(StoredCharacter stored) {
        if (stored == null) {
            return null;
        }
        try {
            if (stored.name == null || !RuneScapeName.isValid(RuneScapeName.normalize(stored.name))) {
                log.warn("Skipping character with invalid name: {}", stored.name);
                return null;
            }
            String name = RuneScapeName.normalize(stored.name);
            Map<String, Integer> storedLevels = stored.baselineLevels;
            Map<String, Long> storedXp = stored.baselineXp;
            if (storedLevels == null) {
                log.warn("Skipping character {} with no baseline levels", name);
                return null;
            }
            EnumMap<Skill, Integer> levels = new EnumMap<>(Skill.class);
            EnumMap<Skill, Long> xp = new EnumMap<>(Skill.class);
            for (Skill skill : Skill.values()) {
                Integer level = storedLevels.get(skill.name());
                if (level == null || level < 1 || level > 126) {
                    log.warn("Skipping character {} with invalid baseline level for {}", name, skill);
                    return null;
                }
                Long skillXp = storedXp == null ? null : storedXp.get(skill.name());
                if (skillXp == null || skillXp < 0L) {
                    // Older/partial files: fall back to the minimum XP for that level.
                    skillXp = XpTable.xpForLevel(level);
                }
                levels.put(skill, level);
                xp.put(skill, skillXp);
            }
            return new TrackedCharacter(name, stored.firstSeenAt, stored.lastSeenAt, levels, xp);
        } catch (IllegalArgumentException e) {
            log.warn("Skipping invalid character entry: {}", e.getMessage());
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
            log.error("Unable to write temporary character store", e);
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return false;
        }

        if (temp.renameTo(file)) {
            return true;
        }
        if (file.exists() && !file.delete()) {
            log.warn("Unable to replace existing character store {}", file);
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
            log.error("Unable to write character store {}", file, e);
            return false;
        }
    }

    private void quarantine(String reason) {
        File parent = file.getParentFile();
        File destination = new File(parent, file.getName() + ".corrupt-" + System.currentTimeMillis());
        if (file.exists() && file.renameTo(destination)) {
            log.warn("Quarantined character store ({}) to {}", reason, destination.getName());
        } else {
            log.warn("Unable to quarantine character store ({})", reason);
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

    private static final class StoreFile {
        int schemaVersion = SCHEMA_VERSION;
        List<StoredCharacter> characters = new ArrayList<>();
    }

    private static final class StoredCharacter {
        String name;
        long firstSeenAt;
        long lastSeenAt;
        Map<String, Integer> baselineLevels;
        Map<String, Long> baselineXp;
    }
}
