package org.bloodwar.battle;

import org.bloodwar.military.types.Enums;
import org.bloodwar.military.types.TroopType;
import org.bloodwar.scenery.Location;
import jadex.bridge.IComponentIdentifier;

/**
 * Tracks troop information for battle management
 */
public class TroopInfo {
    private final IComponentIdentifier troopId;
    private final int team;
    private Location position;
    private Location pendingMovement;
    private int troopCount;
    private Enums.Morale morale;
    private TroopType troopType;
    private boolean alive = true;
    private boolean abilityUsed = false; // Track if special ability was used this turn
    
    public TroopInfo(IComponentIdentifier troopId, int team, Location position, int troopCount, Enums.Morale morale) {
        this(troopId, team, position, troopCount, morale, TroopType.INFANTRY); // Default to infantry
    }
    
    public TroopInfo(IComponentIdentifier troopId, int team, Location position, int troopCount, Enums.Morale morale, TroopType troopType) {
        this.troopId = troopId;
        this.team = team;
        this.position = new Location(position.getX(), position.getY());
        this.troopCount = troopCount;
        this.morale = morale;
        this.troopType = troopType;
    }
    
    public IComponentIdentifier getTroopId() { return troopId; }
    public int getTeam() { return team; }
    public Location getPosition() { return position; }
    public int getTroopCount() { return troopCount; }
    public Enums.Morale getMorale() { return morale; }
    public TroopType getTroopType() { return troopType; }
    public boolean isAlive() { return alive && troopCount > 0; }
    public boolean hasUsedAbility() { return abilityUsed; }
    
    public void setAbilityUsed(boolean used) {
        this.abilityUsed = used;
    }
    
    public void resetTurnState() {
        this.abilityUsed = false;
    }
    
    public void setPosition(Location position) {
        this.position = new Location(position.getX(), position.getY());
    }
    
    public void setPendingMovement(Location target) {
        this.pendingMovement = target;
    }
    
    public boolean hasPendingMovement() {
        return pendingMovement != null;
    }
    
    public Location processPendingMovement() {
        if (pendingMovement != null) {
            setPosition(pendingMovement);
            pendingMovement = null;
        }
        return position;
    }
    
    public void takeCasualties(int casualties) {
        this.troopCount = Math.max(0, this.troopCount - casualties);
        if (this.troopCount == 0) {
            this.alive = false;
        }
        
        // Morale decreases when taking casualties
        if (casualties > 0) {
            decreaseMorale();
        }
    }
    
    public void boostMorale() {
        switch (morale) {
            case Crippled:
                morale = Enums.Morale.Low;
                break;
            case Low:
                morale = Enums.Morale.Normal;
                break;
            case Normal:
                morale = Enums.Morale.High;
                break;
            case High:
                morale = Enums.Morale.Exalted;
                break;
            case Exalted:
                // Already at max
                break;
        }
    }
    
    public void decreaseMorale() {
        switch (morale) {
            case Exalted:
                morale = Enums.Morale.High;
                break;
            case High:
                morale = Enums.Morale.Normal;
                break;
            case Normal:
                morale = Enums.Morale.Low;
                break;
            case Low:
                morale = Enums.Morale.Crippled;
                break;
            case Crippled:
                // Already at min
                break;
        }
    }
    
    @Override
    public String toString() {
        return "TroopInfo{" +
                "id=" + troopId.getName() +
                ", team=" + team +
                ", position=" + position +
                ", troopCount=" + troopCount +
                ", morale=" + morale +
                ", type=" + troopType +
                ", alive=" + alive +
                '}';
    }
}