package org.bloodwar.military.types;

/**
 * Different types of troops with unique combat characteristics.
 * Each type has distinct tactical advantages and weaknesses.
 */
public enum TroopType {
    INFANTRY("⚔️", 0, 0, 0.10, "Balanced and reliable troops"),
    CAVALRY("🐎", 3, -1, 0.15, "Fast strikers with flanking bonuses"),
    ARCHERS("🏹", 1, -2, 0.08, "Ranged attackers, weak in melee"),
    ELITE("👑", 2, 2, 0.20, "Veteran units with superior training");
    
    private final String icon;
    private final int attackBonus;
    private final int defenseBonus;
    private final double criticalChance;
    private final String description;
    
    TroopType(String icon, int attackBonus, int defenseBonus, double criticalChance, String description) {
        this.icon = icon;
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.criticalChance = criticalChance;
        this.description = description;
    }
    
    public String getIcon() {
        return icon;
    }
    
    public int getAttackBonus() {
        return attackBonus;
    }
    
    public int getDefenseBonus() {
        return defenseBonus;
    }
    
    public double getCriticalChance() {
        return criticalChance;
    }
    
    public String getDescription() {
        return description;
    }
    
    /**
     * Get flanking bonus if this troop type excels at flanking
     */
    public int getFlankingBonus() {
        return this == CAVALRY ? 5 : (this == ELITE ? 3 : 2);
    }
    
    /**
     * Check if this troop type has a special ability available
     */
    public boolean hasSpecialAbility(Enums.Morale morale) {
        switch (this) {
            case ELITE:
                return morale.ordinal() >= Enums.Morale.Normal.ordinal();
            case CAVALRY:
                return morale.ordinal() >= Enums.Morale.High.ordinal();
            case ARCHERS:
            case INFANTRY:
                return morale == Enums.Morale.Exalted;
            default:
                return false;
        }
    }
    
    /**
     * Get the name of this troop's special ability
     */
    public String getAbilityName() {
        switch (this) {
            case INFANTRY:
                return "Shield Wall";
            case CAVALRY:
                return "Charge";
            case ARCHERS:
                return "Volley";
            case ELITE:
                return "Battle Hardened";
            default:
                return "None";
        }
    }
    
    /**
     * Get ability description
     */
    public String getAbilityDescription() {
        switch (this) {
            case INFANTRY:
                return "+5 defense for one round";
            case CAVALRY:
                return "Double damage on next attack";
            case ARCHERS:
                return "Attack all nearby enemies";
            case ELITE:
                return "Prevent morale loss";
            default:
                return "";
        }
    }
}
