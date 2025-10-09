package org.bloodwar.military.agents.troop.messages;

import jadex.bridge.IComponentIdentifier;
import org.bloodwar.scenery.Location;

/**
 * Message sent when a troop wants to form or join a squad
 */
public class SquadInviteMessage extends TroopMessage {
    private static final long serialVersionUID = 1L;
    
    private Location position;
    private boolean isLeader;
    
    public SquadInviteMessage(IComponentIdentifier sender, Location position, boolean isLeader) {
        super("SQUAD_INVITE", sender);
        this.position = position;
        this.isLeader = isLeader;
    }
    
    public Location getPosition() {
        return position;
    }
    
    public boolean isLeader() {
        return isLeader;
    }
}
