package com.questcape.core.model;

/**
 * The 24 Old School RuneScape skills, declared in the order used by the official
 * OSRS highscores "lite" feed (Overall is line 0, Attack is line 1, ..., Sailing is line 24).
 */
public enum Skill {
    ATTACK("Attack", "ATK", 0),
    DEFENCE("Defence", "DEF", 1),
    STRENGTH("Strength", "STR", 2),
    HITPOINTS("Hitpoints", "HP", 3),
    RANGED("Ranged", "RNG", 4),
    PRAYER("Prayer", "PRA", 5),
    MAGIC("Magic", "MAG", 6),
    COOKING("Cooking", "COO", 7),
    WOODCUTTING("Woodcutting", "WC", 8),
    FLETCHING("Fletching", "FLE", 9),
    FISHING("Fishing", "FIS", 10),
    FIREMAKING("Firemaking", "FM", 11),
    CRAFTING("Crafting", "CRA", 12),
    SMITHING("Smithing", "SMI", 13),
    MINING("Mining", "MIN", 14),
    HERBLORE("Herblore", "HER", 15),
    AGILITY("Agility", "AGI", 16),
    THIEVING("Thieving", "THI", 17),
    SLAYER("Slayer", "SLA", 18),
    FARMING("Farming", "FAR", 19),
    RUNECRAFT("Runecraft", "RC", 20),
    HUNTER("Hunter", "HUN", 21),
    CONSTRUCTION("Construction", "CON", 22),
    SAILING("Sailing", "SAI", 23);

    /** Number of real skills (excludes Overall). */
    public static final int COUNT = 24;

    private static final Skill[] BY_HISCORES_INDEX = new Skill[COUNT];

    static {
        for (Skill skill : values()) {
            BY_HISCORES_INDEX[skill.hiscoresIndex] = skill;
        }
    }

    private final String displayName;
    private final String badge;
    private final int hiscoresIndex;

    Skill(String displayName, String badge, int hiscoresIndex) {
        this.displayName = displayName;
        this.badge = badge;
        this.hiscoresIndex = hiscoresIndex;
    }

    public String displayName() {
        return displayName;
    }

    /** Short 2-3 character label used on UI badges. */
    public String badge() {
        return badge;
    }

    /** Zero-based index among skill rows in the highscores lite feed (Overall is row 0). */
    public int hiscoresIndex() {
        return hiscoresIndex;
    }

    public static Skill fromHiscoresIndex(int index) {
        if (index < 0 || index >= COUNT) {
            throw new IllegalArgumentException("Unknown skill index: " + index);
        }
        return BY_HISCORES_INDEX[index];
    }
}
