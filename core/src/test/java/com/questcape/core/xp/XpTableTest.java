package com.questcape.core.xp;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class XpTableTest {

    @Test
    public void knownOsrsExperienceValuesMatch() {
        assertEquals(83L, XpTable.xpForLevel(2));
        assertEquals(1_154L, XpTable.xpForLevel(10));
        assertEquals(4_470L, XpTable.xpForLevel(20));
        assertEquals(13_363L, XpTable.xpForLevel(30));
        assertEquals(37_224L, XpTable.xpForLevel(40));
        assertEquals(101_333L, XpTable.xpForLevel(50));
        assertEquals(273_742L, XpTable.xpForLevel(60));
        assertEquals(737_627L, XpTable.xpForLevel(70));
        assertEquals(1_210_421L, XpTable.xpForLevel(75));
        assertEquals(1_986_068L, XpTable.xpForLevel(80));
        assertEquals(5_346_332L, XpTable.xpForLevel(90));
        assertEquals(6_517_253L, XpTable.xpForLevel(92));
        assertEquals(13_034_431L, XpTable.xpForLevel(99));
        assertEquals(188_884_740L, XpTable.xpForLevel(126));
    }

    @Test
    public void levelsAreStrictlyIncreasingAboveOne() {
        for (int level = 2; level <= XpTable.MAX_LEVEL; level++) {
            assertTrue("Level " + level + " should cost more than " + (level - 1),
                    XpTable.xpForLevel(level) > XpTable.xpForLevel(level - 1));
        }
    }

    @Test
    public void xpBetweenHandlesForwardAndBackwardRanges() {
        assertEquals(0L, XpTable.xpBetween(70, 70));
        assertEquals(0L, XpTable.xpBetween(70, 60));
        assertEquals(XpTable.xpForLevel(70) - XpTable.xpForLevel(60), XpTable.xpBetween(60, 70));
        assertEquals(472_794L, XpTable.xpBetween(70, 75));
    }

    @Test
    public void levelZeroIsTreatedAsZeroXp() {
        assertEquals(0L, XpTable.xpForLevel(0));
        assertEquals(0L, XpTable.xpForLevel(-5));
    }

    @Test(expected = IllegalArgumentException.class)
    public void levelAboveMaximumIsRejected() {
        XpTable.xpForLevel(127);
    }
}
