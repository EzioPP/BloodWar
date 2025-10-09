package org.bloodwar.military.agents.troop.messages;

import jadex.bridge.IComponentIdentifier;
import org.bloodwar.scenery.Location;
import org.bloodwar.military.types.Enums;

import java.io.Serializable;

/**
 * Base class for all troop-to-troop messages
 */
public class TroopMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String messageType;
    private IComponentIdentifier sender;
    private long timestamp;
    
    public TroopMessage(String messageType, IComponentIdentifier sender) {
        this.messageType = messageType;
        this.sender = sender;
        this.timestamp = System.currentTimeMillis();
    }
    
    public String getMessageType() {
        return messageType;
    }
    
    public IComponentIdentifier getSender() {
        return sender;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
}
