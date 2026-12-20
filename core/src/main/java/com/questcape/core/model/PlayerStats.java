package com.questcape.core.model;

/**
 * Immutable snapshot of a character's highscores: overall row plus all 24 skills.
 */
public final class PlayerStats {
    private final int overallRank;
    private final int overallLevel;
    private final long overallXp;
    private final java.util.Map<Skill, SkillStat> skills;

    public PlayerStats(int overallRank, int overallLevel, long overallXp,
                       java.util.Map<Skill, SkillStat> skills) {
        if (skills == null) {
            throw new IllegalArgumentException("skills must not be null");
        }
        if (overallXp < 0) {
            throw new IllegalArgumentException("overallXp must not be negative");
        }
        java.util.EnumMap<Skill, SkillStat> copy = new java.util.EnumMap<>(Skill.class);
        for (Skill skill : Skill.values()) {
            SkillStat stat = skills.get(skill);
            if (stat == null) {
                throw new IllegalArgumentException("Missing skill: " + skill);
            }
            copy.put(skill, stat);
        }
        this.overallRank = overallRank;
        this.overallLevel = overallLevel;
        this.overallXp = overallXp;
        this.skills = java.util.Collections.unmodifiableMap(copy);
    }

    public int overallRank() {
        return overallRank;
    }

    public int overallLevel() {
        return overallLevel;
    }

    public long overallXp() {
        return overallXp;
    }

    public SkillStat skill(Skill skill) {
        return skills.get(skill);
    }

    public int level(Skill skill) {
        return skills.get(skill).level();
    }

    public long xp(Skill skill) {
        return skills.get(skill).xp();
    }

    public java.util.Map<Skill, SkillStat> skills() {
        return skills;
    }

    /** Combat level calculated from the current skill levels. */
    public int combatLevel() {
        return CombatLevel.calculate(this);
    }

    /** Sum of the 24 skill levels, derived from the individual skills rather than the feed's total. */
    public int totalLevel() {
        int total = 0;
        for (SkillStat stat : skills.values()) {
            total += stat.level();
        }
        return total;
    }

    public int attackPlusStrength() {
        return level(Skill.ATTACK) + level(Skill.STRENGTH);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PlayerStats)) {
            return false;
        }
        PlayerStats that = (PlayerStats) o;
        return overallRank == that.overallRank
                && overallLevel == that.overallLevel
                && overallXp == that.overallXp
                && skills.equals(that.skills);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(overallRank, overallLevel, overallXp, skills);
    }

    @Override
    public String toString() {
        return "PlayerStats{overallLevel=" + overallLevel + ", overallXp=" + overallXp + '}';
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Test/serialization helper that requires all 24 skills to be supplied. */
    public static final class Builder {
        private int overallRank = SkillStat.UNRANKED;
        private int overallLevel;
        private long overallXp;
        private final java.util.EnumMap<Skill, SkillStat> skills = new java.util.EnumMap<>(Skill.class);

        public Builder overall(int rank, int level, long xp) {
            this.overallRank = rank;
            this.overallLevel = level;
            this.overallXp = xp;
            return this;
        }

        public Builder skill(Skill skill, int rank, int level, long xp) {
            this.skills.put(skill, new SkillStat(rank, level, xp));
            return this;
        }

        public Builder skill(Skill skill, int level, long xp) {
            return skill(skill, SkillStat.UNRANKED, level, xp);
        }

        public PlayerStats build() {
            return new PlayerStats(overallRank, overallLevel, overallXp, skills);
        }
    }
}
