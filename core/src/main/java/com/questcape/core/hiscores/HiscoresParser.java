package com.questcape.core.hiscores;

import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;

import java.util.EnumMap;
import java.util.Map;

/**
 * Parses the official OSRS "lite" highscores CSV:
 *
 * <pre>
 * Overall rank,level,xp
 * Attack rank,level,xp
 * ... 24 skills in {@link Skill} declaration order ...
 * activities... (ignored)
 * </pre>
 */
public final class HiscoresParser {
    private static final int REQUIRED_LINES = 1 + Skill.COUNT;

    public PlayerStats parse(String body) throws HiscoresFormatException {
        if (body == null) {
            throw new HiscoresFormatException("Empty highscores response");
        }
        String normalized = body.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.startsWith("\uFEFF")) {
            normalized = normalized.substring(1);
        }
        String[] lines = normalized.split("\n", -1);

        // Strip trailing blank lines produced by the final newline; keep interior lines intact.
        int lineCount = lines.length;
        while (lineCount > 0 && lines[lineCount - 1].trim().isEmpty()) {
            lineCount--;
        }
        if (lineCount < REQUIRED_LINES) {
            throw new HiscoresFormatException("Expected at least " + REQUIRED_LINES
                    + " highscores rows but found " + lineCount);
        }

        long[] overall = parseTriple(lines[0], "Overall");
        int overallRank = toInt(overall[0], "Overall rank");
        int overallLevel = toInt(overall[1], "Overall level");
        long overallXp = overall[2];

        Map<Skill, SkillStat> skills = new EnumMap<>(Skill.class);
        for (int i = 0; i < Skill.COUNT; i++) {
            Skill skill = Skill.fromHiscoresIndex(i);
            long[] row = parseTriple(lines[i + 1], skill.displayName());
            int rank = toInt(row[0], skill.displayName() + " rank");
            int level = toInt(row[1], skill.displayName() + " level");
            if (level < 0 || level > SkillStat.MAX_LEVEL) {
                throw new HiscoresFormatException("Invalid " + skill.displayName() + " level: " + level);
            }
            if (row[2] < 0) {
                throw new HiscoresFormatException("Invalid " + skill.displayName() + " xp: " + row[2]);
            }
            skills.put(skill, new SkillStat(rank, level, row[2]));
        }

        try {
            return new PlayerStats(overallRank, overallLevel, overallXp, skills);
        } catch (IllegalArgumentException e) {
            throw new HiscoresFormatException("Invalid highscores data: " + e.getMessage(), e);
        }
    }

    private static long[] parseTriple(String rawLine, String label) throws HiscoresFormatException {
        String line = rawLine.trim();
        if (line.isEmpty()) {
            throw new HiscoresFormatException("Missing row for " + label);
        }
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new HiscoresFormatException("Malformed row for " + label + ": expected 3 values");
        }
        try {
            long rank = Long.parseLong(parts[0].trim());
            long level = Long.parseLong(parts[1].trim());
            long xp = Long.parseLong(parts[2].trim());
            return new long[]{rank, level, xp};
        } catch (NumberFormatException e) {
            throw new HiscoresFormatException("Malformed number for " + label, e);
        }
    }

    private static int toInt(long value, String label) throws HiscoresFormatException {
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new HiscoresFormatException("Number out of range for " + label + ": " + value);
        }
        return (int) value;
    }
}
