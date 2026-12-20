package com.questcape.core.hiscores;

import com.questcape.core.TestFixtures;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HiscoresParserTest {
    private final HiscoresParser parser = new HiscoresParser();

    @Test
    public void parsesRealBakerisbeterSnapshot() throws Exception {
        PlayerStats stats = parser.parse(TestFixtures.bakerisbeterHiscores());

        assertEquals(1_058_639, stats.overallRank());
        assertEquals(1771, stats.overallLevel());
        assertEquals(54_828_082L, stats.overallXp());

        assertEquals(94, stats.level(Skill.ATTACK));
        assertEquals(8_089_892L, stats.xp(Skill.ATTACK));
        assertEquals(87, stats.level(Skill.COOKING));
        assertEquals(800_733, stats.skill(Skill.COOKING).rank());
        assertEquals(-1, stats.skill(Skill.MAGIC).rank());
        assertEquals(1_286_487, stats.skill(Skill.DEFENCE).rank());
        assertEquals(80, stats.level(Skill.DEFENCE));
        assertEquals(99, stats.level(Skill.STRENGTH));
        assertEquals(74, stats.level(Skill.MAGIC));
        assertEquals(55, stats.level(Skill.RUNECRAFT));
        assertEquals(57, stats.level(Skill.SAILING));
        assertEquals(206_468L, stats.xp(Skill.SAILING));

        assertEquals(1771, stats.totalLevel());
        assertEquals(114, stats.combatLevel());
        assertEquals(193, stats.attackPlusStrength());
    }

    @Test
    public void acceptsCrlfBomAndTrailingBlankLines() throws Exception {
        String body = "\uFEFF" + TestFixtures.bakerisbeterHiscores()
                .replace("\n", "\r\n") + "\r\n\r\n   \r\n";
        PlayerStats stats = parser.parse(body);
        assertEquals(1771, stats.overallLevel());
        assertEquals(Skill.COUNT, stats.skills().size());
    }

    @Test
    public void ignoresActivityRowsAfterSkills() throws Exception {
        // The fixture already contains activity rows; only the first 25 rows are skills.
        PlayerStats stats = parser.parse(TestFixtures.bakerisbeterHiscores());
        assertEquals(24, stats.skills().size());
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsHtmlErrorPage() throws Exception {
        parser.parse("<!DOCTYPE html><html><head><title>404</title></head><body>no</body></html>");
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsTruncatedFeed() throws Exception {
        String[] lines = TestFixtures.bakerisbeterHiscores().split("\n");
        StringBuilder shortened = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            shortened.append(lines[i]).append('\n');
        }
        parser.parse(shortened.toString());
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsWrongColumnCount() throws Exception {
        parser.parse("1,2,3,4\n" + skillRows(25, "1,1,0"));
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsNonNumericRow() throws Exception {
        parser.parse("1,1771,54828082\n" + skillRows(25, "abc,1,0"));
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsLevelAboveMaximum() throws Exception {
        parser.parse("1,1771,54828082\n" + skillRows(25, "-1,127,0"));
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsNegativeXp() throws Exception {
        parser.parse("1,1771,54828082\n" + skillRows(25, "-1,1,-5"));
    }

    @Test(expected = HiscoresFormatException.class)
    public void rejectsNullBody() throws Exception {
        parser.parse(null);
    }

    @Test
    public void unrankedSkillsWithMinusOneRankAreValid() throws Exception {
        PlayerStats stats = parser.parse("1,1771,54828082\n" + skillRows(25, "-1,1,0"));
        assertEquals(-1, stats.skill(Skill.SAILING).rank());
        assertTrue(stats.skills().containsKey(Skill.SAILING));
        assertFalse(stats.skills().isEmpty());
    }

    private static String skillRows(int count, String row) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(row).append('\n');
        }
        return sb.toString();
    }
}
