package com.questcape.planner.ui.common;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FormatTest {

    @Test
    public void numberUsesCommaSeparators() {
        assertEquals("0", Format.number(0));
        assertEquals("9,500", Format.number(9_500));
        assertEquals("92,787", Format.number(92_787));
        assertEquals("3,468,918", Format.number(3_468_918));
    }

    @Test
    public void compactXpUsesReadableSuffixes() {
        assertEquals("0", Format.compactXp(0));
        assertEquals("9,500", Format.compactXp(9_500));
        assertEquals("93K", Format.compactXp(92_787));
        assertEquals("577K", Format.compactXp(576_654));
        assertEquals("1M", Format.compactXp(1_000_000));
        assertEquals("1M", Format.compactXp(999_600));
        assertEquals("1.2M", Format.compactXp(1_200_000));
        assertEquals("1.23M", Format.compactXp(1_234_567));
        assertEquals("3.47M", Format.compactXp(3_468_918));
    }

    @Test
    public void relativeTimeDescribesMinutesHoursAndDays() {
        long now = 10L * Format.DAY_MS;
        assertEquals("just now", Format.relativeTime(now - 1_000L, now));
        assertEquals("just now", Format.relativeTime(now, now));
        assertEquals("1 min ago", Format.relativeTime(now - Format.MINUTE_MS, now));
        assertEquals("59 min ago", Format.relativeTime(now - 59L * Format.MINUTE_MS, now));
        assertEquals("1 hr ago", Format.relativeTime(now - Format.HOUR_MS, now));
        assertEquals("23 hr ago", Format.relativeTime(now - 23L * Format.HOUR_MS, now));
        assertEquals("1 day ago", Format.relativeTime(now - Format.DAY_MS, now));
        assertEquals("6 days ago", Format.relativeTime(now - 6L * Format.DAY_MS, now));
        String older = Format.relativeTime(now - 30L * Format.DAY_MS, now);
        assertFalse(older.isEmpty());
        assertFalse(older.contains("ago"));
    }

    @Test
    public void percentIsClampedAndRounded() {
        assertEquals("0%", Format.percent(-0.5));
        assertEquals("0%", Format.percent(0.0));
        assertEquals("42%", Format.percent(0.424));
        assertEquals("100%", Format.percent(1.0));
        assertEquals("100%", Format.percent(2.5));
    }

    @Test
    public void futureTimestampIsTreatedAsJustNow() {
        assertTrue(Format.relativeTime(5_000L, 1_000L).equals("just now"));
    }
}
