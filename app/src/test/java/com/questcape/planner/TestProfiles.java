package com.questcape.planner;

import com.questcape.core.hiscores.HiscoresParser;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;
import com.questcape.core.xp.XpTable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/** Shared fixtures for app JVM tests. */
public final class TestProfiles {
    private TestProfiles() {
    }

    public static PlayerStats bakerisbeterStats() {
        try (InputStream in = TestProfiles.class.getResourceAsStream("/bakerisbeter_hiscores.txt")) {
            if (in == null) {
                throw new IllegalStateException("Missing test fixture /bakerisbeter_hiscores.txt");
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new HiscoresParser().parse(out.toString(StandardCharsets.UTF_8.name()));
        } catch (IOException | com.questcape.core.hiscores.HiscoresFormatException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PlayerStats withSkill(PlayerStats base, Skill skill, int level, long xp) {
        Map<Skill, SkillStat> map = new EnumMap<>(Skill.class);
        for (Skill s : Skill.values()) {
            map.put(s, base.skill(s));
        }
        map.put(skill, new SkillStat(SkillStat.UNRANKED, level, xp));
        return new PlayerStats(base.overallRank(), base.overallLevel(), base.overallXp(), map);
    }

    public static PlayerStats maxedStats() {
        PlayerStats.Builder builder = PlayerStats.builder().overall(1, 2277, 300_000_000L);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 99, XpTable.xpForLevel(99));
        }
        return builder.build();
    }

    public static PlayerStats levelFiftyAccount() {
        long xp = XpTable.xpForLevel(50);
        PlayerStats.Builder builder = PlayerStats.builder().overall(100, 1200, 24 * xp);
        for (Skill skill : Skill.values()) {
            builder.skill(skill, 50, xp);
        }
        return builder.build();
    }
}
