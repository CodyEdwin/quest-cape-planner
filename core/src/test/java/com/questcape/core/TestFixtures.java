package com.questcape.core;

import com.questcape.core.hiscores.HiscoresFormatException;
import com.questcape.core.hiscores.HiscoresParser;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/** Shared test fixtures for the pure Java core. */
public final class TestFixtures {
    private TestFixtures() {
    }

    public static String bakerisbeterHiscores() {
        try (InputStream in = TestFixtures.class.getResourceAsStream("/bakerisbeter_hiscores.txt")) {
            if (in == null) {
                throw new IllegalStateException("Missing fixture /bakerisbeter_hiscores.txt");
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PlayerStats bakerisbeterStats() {
        try {
            return new HiscoresParser().parse(bakerisbeterHiscores());
        } catch (HiscoresFormatException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Returns a copy of {@code base} with one skill replaced. */
    public static PlayerStats withSkill(PlayerStats base, Skill skill, int level, long xp) {
        Map<Skill, SkillStat> map = new EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            map.put(s, base.skill(s));
        }
        map.put(skill, new SkillStat(SkillStat.UNRANKED, level, xp));
        return new PlayerStats(base.overallRank(), base.overallLevel(), base.overallXp(), map);
    }

    public static PlayerStats freshAccount() {
        PlayerStats.Builder builder = PlayerStats.builder().overall(0, 24, 0L);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 1, 0L);
        }
        return builder.build();
    }

    public static PlayerStats maxedAccount() {
        PlayerStats.Builder builder = PlayerStats.builder().overall(1, 2277, 0L);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 99, 13_034_431L);
        }
        return builder.build();
    }
}
