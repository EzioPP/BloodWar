package org.bloodwar.scenery;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the battle map with terrain and entity tracking.
 */
public class Map {
    private int width;
    private int height;
    private String terrainType;
    private String[][] terrain;
    private HashMap<Location, Object> entities;

    /**
     * Constructor for creating a battle map.
     * @param width The width of the map
     * @param height The height of the map
     * @param terrainType The default terrain type
     */
    public Map(int width, int height, String terrainType) {
        this.width = width;
        this.height = height;
        this.terrainType = terrainType;
        this.terrain = new String[width][height];
        this.entities = new HashMap<>();
        
        // Initialize all terrain cells with the default terrain type
        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {
                terrain[i][j] = terrainType;
            }
        }
    }

    /**
     * Get the width of the map.
     * @return The width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Get the height of the map.
     * @return The height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Get the default terrain type.
     * @return The terrain type
     */
    public String getTerrainType() {
        return terrainType;
    }

    /**
     * Get the terrain at a specific location.
     * @param location The location
     * @return The terrain type at that location
     */
    public String getTerrainAt(Location location) {
        if (isValidLocation(location)) {
            return terrain[(int)location.getX()][(int)location.getY()];
        }
        return null;
    }

    /**
     * Set the terrain at a specific location.
     * @param location The location
     * @param terrainType The terrain type to set
     */
    public void setTerrainAt(Location location, String terrainType) {
        if (isValidLocation(location)) {
            terrain[(int)location.getX()][(int)location.getY()] = terrainType;
        }
    }

    /**
     * Check if a location is valid (within map boundaries).
     * @param location The location to check
     * @return True if valid, false otherwise
     */
    public boolean isValidLocation(Location location) {
        return location != null && 
               location.getX() >= 0 && location.getX() < width &&
               location.getY() >= 0 && location.getY() < height;
    }

    /**
     * Place an entity at a location.
     * @param location The location
     * @param entity The entity to place
     * @return True if successful, false otherwise
     */
    public boolean placeEntity(Location location, Object entity) {
        if (isValidLocation(location) && !entities.containsKey(location)) {
            entities.put(location, entity);
            return true;
        }
        return false;
    }

    /**
     * Remove an entity from a location.
     * @param location The location
     * @return The removed entity, or null if none existed
     */
    public Object removeEntity(Location location) {
        return entities.remove(location);
    }

    /**
     * Get the entity at a location.
     * @param location The location
     * @return The entity at that location, or null if none exists
     */
    public Object getEntityAt(Location location) {
        return entities.get(location);
    }

    /**
     * Check if a location is occupied by an entity.
     * @param location The location
     * @return True if occupied, false otherwise
     */
    public boolean isOccupied(Location location) {
        return entities.containsKey(location);
    }

    /**
     * Get all occupied locations.
     * @return List of occupied locations
     */
    public List<Location> getOccupiedLocations() {
        return new ArrayList<>(entities.keySet());
    }

    /**
     * Find neighboring locations within a certain range.
     * @param center The center location
     * @param range The range (radius)
     * @return List of locations within range
     */
    public List<Location> getLocationsInRange(Location center, int range) {
        List<Location> locations = new ArrayList<>();
        
        for (int x = Math.max(0, (int)center.getX() - range);
             x <= Math.min(width - 1, (int)center.getX() + range); x++) {
            for (int y = Math.max(0, (int)center.getY() - range);
                 y <= Math.min(height - 1, (int)center.getY() + range); y++) {
                Location loc = new Location(x, y);
                if (center.getDistance(loc) <= range) {
                    locations.add(loc);
                }
            }
        }
        
        return locations;
    }

    /**
     * Clear all entities from the map.
     */
    public void clearEntities() {
        entities.clear();
    }

    @Override
    public String toString() {
        return "Map(" + width + "x" + height + ", " + terrainType + ")";
    }
}
