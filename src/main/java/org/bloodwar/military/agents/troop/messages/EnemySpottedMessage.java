package org.bloodwar.military.agents.troop.messages;

import jadex.bridge.IComponentIdentifier;
import org.bloodwar.scenery.Location;

/**
 * Message sent when a troop spots an enemy
 */
public class EnemySpottedMessage extends TroopMessage {
    private static final long serialVersionUID = 1L;
    
    private IComponentIdentifier enemyId;
    private Location enemyPosition;
    private int estimatedStrength;
    
    public EnemySpottedMessage(IComponentIdentifier sender, IComponentIdentifier enemyId, 
                              Location enemyPosition, int estimatedStrength) {
        super("ENEMY_SPOTTED", sender);
        this.enemyId = enemyId;
        this.enemyPosition = enemyPosition;
        this.estimatedStrength = estimatedStrength;
    }
    
    public IComponentIdentifier getEnemyId() {
        return enemyId;
    }
    
    public Location getEnemyPosition() {
        return enemyPosition;
    }
    
    public int getEstimatedStrength() {
        return estimatedStrength;
    }
}
