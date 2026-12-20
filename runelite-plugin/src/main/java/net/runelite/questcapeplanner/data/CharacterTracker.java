package net.runelite.questcapeplanner.data;

import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tracks characters automatically, keyed case-insensitively by character name.
 * The first time a character is seen its baseline stats are stored; later snapshots
 * reuse that baseline so progress is measured from when the plugin first started
 * tracking the character.
 */
public final class CharacterTracker {
    private static final Logger log = LoggerFactory.getLogger(CharacterTracker.class);
    private static final long TOUCH_INTERVAL_MS = 60_000L;

    private final CharacterStore store;
    private final Map<String, TrackedCharacter> characters = new LinkedHashMap<>();

    public CharacterTracker(CharacterStore store) {
        this.store = store;
        List<TrackedCharacter> loaded = store.load();
        if (loaded != null) {
            for (TrackedCharacter character : loaded) {
                if (character == null) {
                    continue;
                }
                String key = key(character.name());
                if (key == null || characters.containsKey(key)) {
                    continue;
                }
                characters.put(key, character);
            }
        }
    }

    /** Looks up a character by display name (case-insensitive), or {@code null}. */
    public synchronized TrackedCharacter find(String name) {
        String key = key(name);
        return key == null ? null : characters.get(key);
    }

    /**
     * Returns the tracked record for {@code name}, creating it with the current stats as
     * the baseline if this is the first time the character is seen. Existing records keep
     * their baseline and only refresh display-name casing / last-seen time.
     */
    public synchronized TrackedCharacter ensure(String name, PlayerStats stats, long nowMillis) {
        String clean = RuneScapeName.normalize(name);
        String key = key(clean);
        if (key == null) {
            throw new IllegalArgumentException("Invalid character name");
        }
        TrackedCharacter existing = characters.get(key);
        if (existing == null) {
            TrackedCharacter created = TrackedCharacter.start(clean, stats, nowMillis);
            characters.put(key, created);
            persist();
            return created;
        }
        boolean renamed = !existing.name().equals(clean);
        boolean staleSeen = nowMillis - existing.lastSeenAtMillis() >= TOUCH_INTERVAL_MS;
        if (renamed || staleSeen) {
            TrackedCharacter updated = existing.seen(clean, nowMillis);
            characters.put(key, updated);
            persist();
            return updated;
        }
        return existing;
    }

    public synchronized int trackedCount() {
        return characters.size();
    }

    private void persist() {
        if (!store.save(new ArrayList<>(characters.values()))) {
            log.warn("Failed to persist character baselines");
        }
    }

    private static String key(String name) {
        if (name == null) {
            return null;
        }
        String normalized = RuneScapeName.normalize(name).toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }
}
