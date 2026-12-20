package com.questcape.planner.ui.common;

import com.questcape.core.model.Skill;

/** Per-skill badge colours matching the app's dark gold/teal palette. */
public final class SkillPalette {
    private SkillPalette() {
    }

    public static int colorFor(Skill skill) {
        switch (skill) {
            case ATTACK:
                return 0xFFB4534B;
            case DEFENCE:
                return 0xFF4F74B8;
            case STRENGTH:
                return 0xFF3E8E6B;
            case HITPOINTS:
                return 0xFFC24F5C;
            case RANGED:
                return 0xFF6C9A4B;
            case PRAYER:
                return 0xFF5E93B8;
            case MAGIC:
                return 0xFF5B6FC9;
            case COOKING:
                return 0xFFC98A4B;
            case WOODCUTTING:
                return 0xFF4E8A57;
            case FLETCHING:
                return 0xFF8B6F47;
            case FISHING:
                return 0xFF3F8FB0;
            case FIREMAKING:
                return 0xFFD2693C;
            case CRAFTING:
                return 0xFFA0714F;
            case SMITHING:
                return 0xFF6F7C8A;
            case MINING:
                return 0xFF5D7FA3;
            case HERBLORE:
                return 0xFF2F8F7A;
            case AGILITY:
                return 0xFF3E8E9E;
            case THIEVING:
                return 0xFF8A6FA8;
            case SLAYER:
                return 0xFFA0524D;
            case FARMING:
                return 0xFF6E9C4A;
            case RUNECRAFT:
                return 0xFFA8842C;
            case HUNTER:
                return 0xFF7A8F52;
            case CONSTRUCTION:
                return 0xFFB07A4A;
            case SAILING:
                return 0xFF3F8FA8;
            default:
                return 0xFF4A5A6A;
        }
    }

    public static int badgeTextColor() {
        return 0xFFFFFFFF;
    }
}
