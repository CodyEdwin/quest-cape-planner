package com.questcape.core.model;

/**
 * Old School RuneScape combat level formula (members):
 *
 * <pre>
 * base  = 0.25 * (Defence + Hitpoints + floor(Prayer / 2))
 * melee = 0.325 * (Attack + Strength)
 * range = 0.325 * floor(Ranged * 1.5)
 * mage  = 0.325 * floor(Magic * 1.5)
 * combat = floor(base + max(melee, range, mage))
 * </pre>
 */
public final class CombatLevel {
    private CombatLevel() {
    }

    public static int calculate(PlayerStats stats) {
        double base = 0.25 * (stats.level(Skill.DEFENCE)
                + stats.level(Skill.HITPOINTS)
                + Math.floor(stats.level(Skill.PRAYER) / 2.0));
        double melee = 0.325 * (stats.level(Skill.ATTACK) + stats.level(Skill.STRENGTH));
        double ranged = 0.325 * Math.floor(stats.level(Skill.RANGED) * 1.5);
        double magic = 0.325 * Math.floor(stats.level(Skill.MAGIC) * 1.5);
        return (int) Math.floor(base + Math.max(melee, Math.max(ranged, magic)));
    }
}
