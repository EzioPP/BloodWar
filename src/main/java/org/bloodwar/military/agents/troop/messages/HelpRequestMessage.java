package org.bloodwar.military.agents.troop.messages;

import jadex.bridge.IComponentIdentifier;
import org.bloodwar.scenery.Location;
import org.bloodwar.military.types.Enums;

/**
 * Message sent when a troop needs help
 */
public class HelpRequestMessage extends TroopMessage {
    private static final long serialVersionUID = 1L;
    
    private Location position;
    private double healthPercent;
    private Enums.Morale morale;
    private String reason;
    
    public HelpRequestMessage(IComponentIdentifier sender, Location position, 
                             double healthPercent, Enums.Morale morale, String reason) {
        super("NEED_HELP", sender);
        this.position = position;
        this.healthPercent = healthPercent;
        this.morale = morale;
        this.reason = reason;
    }
    
    public Location getPosition() {
        return position;
    }
    
    public double getHealthPercent() {
        return healthPercent;
    }
    
    public Enums.Morale getMorale() {
        return morale;
    }
    
    public String getReason() {
        return reason;
    }
}
