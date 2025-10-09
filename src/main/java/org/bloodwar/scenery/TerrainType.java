package org.bloodwar.scenery;

/**
 * Types of terrain on the battlefield.
 * Each terrain type provides different tactical advantages/disadvantages.
 */
public enum TerrainType {
    PLAINS(0, 0, 1.0, 0),      // No bonuses, standard movement
    HILL(2, 1, 0.9, 0),        // +2 attack from high ground, +1 defense, -10% movement speed
    FOREST(0, 2, 0.8, 0),      // +2 defense (cover), -20% movement speed
    RIVER(-1, -1, 0.5, -1),    // -1 attack, -1 defense (vulnerable), -50% movement, -1 morale
    SWAMP(-1, 0, 0.6, -2);     // -1 attack (difficult terrain), -40% movement, -2 morale (depressing)
    
    private final int attackBonus;
    private final int defenseBonus;
    private final double movementMultiplier;
    private final int moraleEffect;
    
    TerrainType(int attackBonus, int defenseBonus, double movementMultiplier, int moraleEffect) {
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.movementMultiplier = movementMultiplier;
        this.moraleEffect = moraleEffect;
    }
    
    public int getAttackBonus() {
        return attackBonus;
    }
    
    public int getDefenseBonus() {
        return defenseBonus;
    }
    
    public double getMovementMultiplier() {
        return movementMultiplier;
    }
    
    public int getMoraleEffect() {
        return moraleEffect;
    }
    
    /**
     * Returns a symbol for visualization
     */
    public char getSymbol() {
        switch (this) {
            case PLAINS: return '.';
            case HILL: return '^';
            case FOREST: return '♣';
            case RIVER: return '≈';
            case SWAMP: return '~';
            default: return '?';
        }
    }
    
    /**
     * Returns true if this terrain is advantageous (provides combat bonuses)
     */
    public boolean isAdvantageous() {
        return attackBonus > 0 || defenseBonus > 0;
    }
    
    /**
     * Returns true if this terrain should be avoided (heavy penalties)
     */
    public boolean isDisadvantageous() {
        return (attackBonus + defenseBonus) < -1 || moraleEffect < -1;
    }
}
