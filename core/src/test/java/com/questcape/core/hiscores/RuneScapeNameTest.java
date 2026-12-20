package com.questcape.core.hiscores;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RuneScapeNameTest {

    @Test
    public void normalizesWhitespace() {
        assertEquals("Lynx Titan", RuneScapeName.normalize("  Lynx   Titan  "));
        assertEquals("bakerisbeter", RuneScapeName.normalize("bakerisbeter"));
        assertEquals("", RuneScapeName.normalize(null));
        assertEquals("", RuneScapeName.normalize("   "));
    }

    @Test
    public void acceptsValidNames() {
        assertTrue(RuneScapeName.isValid("Zezima"));
        assertTrue(RuneScapeName.isValid("bakerisbeter"));
        assertTrue(RuneScapeName.isValid("Lynx Titan"));
        assertTrue(RuneScapeName.isValid("Iron_Man42"));
        assertTrue(RuneScapeName.isValid("A"));
        assertTrue(RuneScapeName.isValid("TwelveChars1"));
    }

    @Test
    public void rejectsInvalidNames() {
        assertFalse(RuneScapeName.isValid(""));
        assertFalse(RuneScapeName.isValid("   "));
        assertFalse(RuneScapeName.isValid("ThirteenChars"));
        assertFalse(RuneScapeName.isValid("<script>"));
        assertFalse(RuneScapeName.isValid("name?x=1"));
        assertFalse(RuneScapeName.isValid("emoji\ud83d\ude00"));
        assertFalse(RuneScapeName.isValid("line\nbreak"));
    }
}
