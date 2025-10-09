package org.bloodwar.battle;

import org.bloodwar.military.types.Enums;
import org.bloodwar.military.types.TroopType;
import org.bloodwar.scenery.Location;
import org.bloodwar.scenery.TerrainType;

import java.util.Random;

/**
 * Advanced combat calculations including critical hits, flanking, and special abilities
 */
public class CombatModifiers {
    private static final Random random = new Random();
    
    // Combat constants
    private static final double CRITICAL_HIT_MULTIPLIER = 2.0;
    private static final double GLANCING_BLOW_MULTIPLIER = 0.5;
    private static final int FLANKING_RANGE = 3; // Grid distance to be considered flanking
    
    /**
     * Check if an attack is a critical hit
     */
    public static boolean isCriticalHit(TroopType troopType, Enums.Morale morale) {
        double baseCritChance = troopType.getCriticalChance();
        double moraleBonus = getMoraleCritBonus(morale);
        double totalChance = baseCritChance + moraleBonus;
        
        return random.nextDouble() < totalChance;
    }
    
    /**
     * Check if an attack is a glancing blow (weak hit)
     */
    public static boolean isGlancingBlow(Enums.Morale morale) {
        double glancingChance = morale == Enums.Morale.Crippled ? 0.30 : 
                               morale == Enums.Morale.Low ? 0.15 : 0.05;
        return random.nextDouble() < glancingChance;
    }
    
    /**
     * Get morale bonus to critical chance
     */
    private static double getMoraleCritBonus(Enums.Morale morale) {
        switch (morale) {
            case Exalted: return 0.10;
            case High: return 0.05;
            case Normal: return 0.0;
            case Low: return -0.03;
            case Crippled: return -0.05;
            default: return 0.0;
        }
    }
    
    /**
     * Calculate flanking bonus if attacker has allies nearby and defender doesn't
     */
    public static int calculateFlankingBonus(TroopInfo attacker, TroopInfo defender, 
                                             java.util.Map<Location, TroopInfo> troopPositions) {
        int attackerAlliesNearby = countNearbyAllies(attacker, troopPositions);
        int defenderAlliesNearby = countNearbyAllies(defender, troopPositions);
        
        // Flanking occurs when attacker has numerical superiority nearby
        if (attackerAlliesNearby > defenderAlliesNearby) {
            return attacker.getTroopType().getFlankingBonus();
        }
        
        return 0;
    }
    
    /**
     * Count nearby allied troops
     */
    private static int countNearbyAllies(TroopInfo troop, java.util.Map<Location, TroopInfo> troopPositions) {
        int count = 0;
        for (TroopInfo other : troopPositions.values()) {
            if (other.getTeam() == troop.getTeam() && 
                other.getTroopId() != troop.getTroopId() &&
                other.isAlive()) {
                int distance = troop.getPosition().getManhattanDistance(other.getPosition());
                if (distance <= FLANKING_RANGE) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Apply damage multiplier based on combat result
     */
    public static int applyDamageMultiplier(int baseCasualties, boolean isCritical, boolean isGlancing) {
        if (isCritical) {
            return (int) (baseCasualties * CRITICAL_HIT_MULTIPLIER);
        } else if (isGlancing) {
            return Math.max(1, (int) (baseCasualties * GLANCING_BLOW_MULTIPLIER));
        }
        return baseCasualties;
    }
    
    /**
     * Check for special combat events (rout, last stand, etc.)
     */
    public static CombatEvent checkForSpecialEvent(TroopInfo troop, int casualties) {
        // Last Stand - triggered when troop is almost destroyed
        if (troop.getTroopCount() <= 5 && troop.getMorale().ordinal() >= Enums.Morale.High.ordinal()) {
            if (random.nextDouble() < 0.25) { // 25% chance
                return CombatEvent.LAST_STAND;
            }
        }
        
        // Rout - triggered when taking heavy casualties with low morale
        if (casualties >= troop.getTroopCount() * 0.4 && 
            troop.getMorale().ordinal() <= Enums.Morale.Low.ordinal()) {
            if (random.nextDouble() < 0.30) { // 30% chance
                return CombatEvent.ROUT;
            }
        }
        
        // Rally - triggered by high morale under pressure
        if (troop.getTroopCount() <= 15 && troop.getMorale() == Enums.Morale.Exalted) {
            if (random.nextDouble() < 0.20) { // 20% chance
                return CombatEvent.RALLY;
            }
        }
        
        // Heroic Defense - elite troops defending
        if (troop.getTroopType() == TroopType.ELITE && casualties > 0) {
            if (random.nextDouble() < 0.15) { // 15% chance
                return CombatEvent.HEROIC_DEFENSE;
            }
        }
        
        return CombatEvent.NONE;
    }
    
    /**
     * Get terrain type advantage/disadvantage matchup
     * Some troop types perform better on certain terrains
     */
    public static int getTerrainMatchupBonus(TroopType troopType, TerrainType terrain) {
        // Cavalry excels on plains, struggles in forests and swamps
        if (troopType == TroopType.CAVALRY) {
            if (terrain == TerrainType.PLAINS) return 2;
            if (terrain == TerrainType.FOREST || terrain == TerrainType.SWAMP) return -2;
        }
        
        // Archers benefit from high ground
        if (troopType == TroopType.ARCHERS) {
            if (terrain == TerrainType.HILL) return 3;
        }
        
        // Infantry is adaptable, slight bonus in forests
        if (troopType == TroopType.INFANTRY) {
            if (terrain == TerrainType.FOREST) return 1;
        }
        
        return 0;
    }
    
    /**
     * Special combat events that can occur
     */
    public enum CombatEvent {
        NONE,
        LAST_STAND,      // Small force fights with increased effectiveness
        ROUT,            // Troops flee, taking extra casualties
        RALLY,           // Troops recover and boost nearby allies
        HEROIC_DEFENSE   // Elite troops inspire others
    }
}
