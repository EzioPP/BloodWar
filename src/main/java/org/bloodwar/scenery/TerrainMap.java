package org.bloodwar.scenery;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manages the terrain layout of the battlefield.
 * Generates realistic terrain features using procedural generation.
 */
public class TerrainMap {
    private final int width;
    private final int height;
    private final TerrainType[][] terrain;
    private final Random random;
    
    public TerrainMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.terrain = new TerrainType[width][height];
        this.random = new Random();
        generateTerrain();
    }
    
    /**
     * Generate terrain using a simple procedural algorithm
     */
    private void generateTerrain() {
        // Start with all plains
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                terrain[x][y] = TerrainType.PLAINS;
            }
        }
        
        // Add hills (3-5 clusters)
        int hillCount = 3 + random.nextInt(3);
        for (int i = 0; i < hillCount; i++) {
            addTerrainCluster(TerrainType.HILL, 2 + random.nextInt(3));
        }
        
        // Add forests (4-6 clusters)
        int forestCount = 4 + random.nextInt(3);
        for (int i = 0; i < forestCount; i++) {
            addTerrainCluster(TerrainType.FOREST, 3 + random.nextInt(4));
        }
        
        // Add 1-2 rivers (horizontal or vertical)
        int riverCount = 1 + random.nextInt(2);
        for (int i = 0; i < riverCount; i++) {
            addRiver();
        }
        
        // Add swamps (2-3 small clusters)
        int swampCount = 2 + random.nextInt(2);
        for (int i = 0; i < swampCount; i++) {
            addTerrainCluster(TerrainType.SWAMP, 2 + random.nextInt(2));
        }
    }
    
    /**
     * Add a cluster of terrain of a specific type
     */
    private void addTerrainCluster(TerrainType type, int size) {
        int centerX = random.nextInt(width);
        int centerY = random.nextInt(height);
        
        for (int i = 0; i < size; i++) {
            int x = centerX + random.nextInt(5) - 2; // +/- 2 from center
            int y = centerY + random.nextInt(5) - 2;
            
            if (isValidPosition(x, y) && terrain[x][y] == TerrainType.PLAINS) {
                terrain[x][y] = type;
            }
        }
    }
    
    /**
     * Add a river crossing the map
     */
    private void addRiver() {
        boolean horizontal = random.nextBoolean();
        
        if (horizontal) {
            // Horizontal river with some meandering
            int y = height / 3 + random.nextInt(height / 3);
            for (int x = 0; x < width; x++) {
                int yOffset = random.nextInt(3) - 1; // Meander +/- 1
                int actualY = Math.max(0, Math.min(height - 1, y + yOffset));
                if (terrain[x][actualY] == TerrainType.PLAINS) {
                    terrain[x][actualY] = TerrainType.RIVER;
                }
            }
        } else {
            // Vertical river with some meandering
            int x = width / 3 + random.nextInt(width / 3);
            for (int y = 0; y < height; y++) {
                int xOffset = random.nextInt(3) - 1; // Meander +/- 1
                int actualX = Math.max(0, Math.min(width - 1, x + xOffset));
                if (terrain[actualX][y] == TerrainType.PLAINS) {
                    terrain[actualX][y] = TerrainType.RIVER;
                }
            }
        }
    }
    
    /**
     * Get terrain type at a specific location
     */
    public TerrainType getTerrainAt(Location loc) {
        return getTerrainAt((int) loc.getX(), (int) loc.getY());
    }
    
    /**
     * Get terrain type at specific coordinates
     */
    public TerrainType getTerrainAt(int x, int y) {
        if (!isValidPosition(x, y)) {
            return TerrainType.PLAINS; // Default to plains for out-of-bounds
        }
        return terrain[x][y];
    }
    
    /**
     * Find all terrain tiles of a specific type
     */
    public List<TerrainTile> findTerrainOfType(TerrainType type) {
        List<TerrainTile> tiles = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (terrain[x][y] == type) {
                    tiles.add(new TerrainTile(new Location(x, y), type));
                }
            }
        }
        return tiles;
    }
    
    /**
     * Find all advantageous terrain tiles near a location
     */
    public List<TerrainTile> findAdvantagousTerrainNear(Location center, int radius) {
        List<TerrainTile> advantageous = new ArrayList<>();
        
        int centerX = (int) center.getX();
        int centerY = (int) center.getY();
        
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                if (isValidPosition(x, y)) {
                    TerrainType type = terrain[x][y];
                    if (type.isAdvantageous()) {
                        advantageous.add(new TerrainTile(new Location(x, y), type));
                    }
                }
            }
        }
        
        return advantageous;
    }
    
    /**
     * Get terrain in a radius around a location
     */
    public List<TerrainTile> getTerrainInRadius(Location center, int radius) {
        List<TerrainTile> tiles = new ArrayList<>();
        
        int centerX = (int) center.getX();
        int centerY = (int) center.getY();
        
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                if (isValidPosition(x, y)) {
                    tiles.add(new TerrainTile(new Location(x, y), terrain[x][y]));
                }
            }
        }
        
        return tiles;
    }
    
    /**
     * Find the nearest terrain of a specific type
     */
    public TerrainTile findNearestTerrain(Location start, TerrainType type) {
        TerrainTile nearest = null;
        int minDistance = Integer.MAX_VALUE;
        
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (terrain[x][y] == type) {
                    Location loc = new Location(x, y);
                    int distance = start.getManhattanDistance(loc);
                    if (distance < minDistance) {
                        minDistance = distance;
                        nearest = new TerrainTile(loc, type);
                    }
                }
            }
        }
        
        return nearest;
    }
    
    /**
     * Generate a simple ASCII visualization of the terrain
     */
    public String visualize() {
        StringBuilder sb = new StringBuilder();
        sb.append("Terrain Map (").append(width).append("x").append(height).append("):\n");
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sb.append(terrain[x][y].getSymbol());
            }
            sb.append("\n");
        }
        
        sb.append("\nLegend: . = Plains, ^ = Hill, ♣ = Forest, ≈ = River, ~ = Swamp\n");
        return sb.toString();
    }
    
    private boolean isValidPosition(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
    
    public int getWidth() {
        return width;
    }
    
    public int getHeight() {
        return height;
    }
}
