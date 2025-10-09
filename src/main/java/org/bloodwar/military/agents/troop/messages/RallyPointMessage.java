package org.bloodwar.military.agents.troop.messages;

import jadex.bridge.IComponentIdentifier;
import org.bloodwar.scenery.Location;

/**
 * Message sent to coordinate troop movements to a rally point
 */
public class RallyPointMessage extends TroopMessage {
    private static final long serialVersionUID = 1L;
    
    private Location rallyPoint;
    private String purpose;
    
    public RallyPointMessage(IComponentIdentifier sender, Location rallyPoint, String purpose) {
        super("RALLY_POINT", sender);
        this.rallyPoint = rallyPoint;
        this.purpose = purpose;
    }
    
    public Location getRallyPoint() {
        return rallyPoint;
    }
    
    public String getPurpose() {
        return purpose;
    }
}
