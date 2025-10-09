package org.bloodwar.scenery;

/**
 * Represents a single tile of terrain on the battlefield grid.
 */
public class TerrainTile {
    private final Location location;
    private final TerrainType type;
    
    public TerrainTile(Location location, TerrainType type) {
        this.location = location;
        this.type = type;
    }
    
    public Location getLocation() {
        return location;
    }
    
    public TerrainType getType() {
        return type;
    }
    
    public int getX() {
        return (int) location.getX();
    }
    
    public int getY() {
        return (int) location.getY();
    }
    
    @Override
    public String toString() {
        return type.name() + " at " + location;
    }
}
