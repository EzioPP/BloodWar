package org.bloodwar.battle;

import org.bloodwar.scenery.Location;
import jadex.bridge.IComponentIdentifier;

/**
 * Tracks commander information for battle management
 */
public class CommanderInfo {
    private final IComponentIdentifier commanderId;
    private final int team;
    private Location position;
    private boolean alive = true;
    
    public CommanderInfo(IComponentIdentifier commanderId, int team, Location position) {
        this.commanderId = commanderId;
        this.team = team;
        this.position = new Location(position.getX(), position.getY());
    }
    
    public IComponentIdentifier getCommanderId() { return commanderId; }
    public int getTeam() { return team; }
    public Location getPosition() { return position; }
    public boolean isAlive() { return alive; }
    
    public void setPosition(Location position) {
        this.position = new Location(position.getX(), position.getY());
    }
    
    public void setAlive(boolean alive) {
        this.alive = alive;
    }
    
    @Override
    public String toString() {
        return "CommanderInfo{" +
                "id=" + commanderId.getName() +
                ", team=" + team +
                ", position=" + position +
                ", alive=" + alive +
                '}';
    }
}