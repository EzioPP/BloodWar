package org.bloodwar.scenery;

/**
 * Represents a 2D location with x and y coordinates.
 * Now supports both floating point and integer grid coordinates.
 */
public class Location {

    public static final double DEFAULT_TOLERANCE = 0.001;

    private double x;
    private double y;

    public Location() {}

    public Location(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    /**
     * Constructor for grid-based coordinates (integers)
     */
    public Location(int gridX, int gridY) {
        this.x = gridX;
        this.y = gridY;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getDistance(Location other) {
        double dx = other.x - this.x;
        double dy = other.y - this.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
    
    /**
     * Calculate Manhattan distance for grid-based movement
     */
    public int getManhattanDistance(Location other) {
        return Math.abs(getGridX() - other.getGridX()) + Math.abs(getGridY() - other.getGridY());
    }
    
    /**
     * Get integer grid X coordinate
     */
    public int getGridX() {
        return (int) Math.round(x);
    }
    
    /**
     * Get integer grid Y coordinate
     */
    public int getGridY() {
        return (int) Math.round(y);
    }
    
    /**
     * Move to adjacent grid position in specified direction
     * @param direction 0=North, 1=East, 2=South, 3=West
     * @return new Location in the specified direction
     */
    public Location getAdjacentGridPosition(int direction) {
        switch (direction) {
            case 0: // North
                return new Location(getGridX(), getGridY() - 1);
            case 1: // East
                return new Location(getGridX() + 1, getGridY());
            case 2: // South
                return new Location(getGridX(), getGridY() + 1);
            case 3: // West
                return new Location(getGridX() - 1, getGridY());
            default:
                return new Location(getGridX(), getGridY()); // Stay in place
        }
    }
    
    /**
     * Move one step toward target location on grid
     * Now moves diagonally when both X and Y differ, for more direct path
     */
    public Location moveTowardGrid(Location target) {
        int currentX = getGridX();
        int currentY = getGridY();
        int targetX = target.getGridX();
        int targetY = target.getGridY();
        
        int newX = currentX;
        int newY = currentY;
        
        // Calculate differences
        int dx = targetX - currentX;
        int dy = targetY - currentY;
        
        // Move diagonally when both X and Y need adjustment
        // This creates more direct movement toward the enemy
        if (dx != 0 && dy != 0) {
            // Move diagonally
            newX = currentX + (dx > 0 ? 1 : -1);
            newY = currentY + (dy > 0 ? 1 : -1);
        } else if (dx != 0) {
            // Only X needs adjustment
            newX = currentX + (dx > 0 ? 1 : -1);
        } else if (dy != 0) {
            // Only Y needs adjustment
            newY = currentY + (dy > 0 ? 1 : -1);
        }
        
        return new Location(newX, newY);
    }

    public boolean isNear(Location other) {
        return getDistance(other) <= DEFAULT_TOLERANCE;
    }

    public boolean isNear(Location other, double tolerance) {
        return getDistance(other) <= tolerance;
    }
    
    /**
     * Check if locations are adjacent on grid (1 cell away)
     */
    public boolean isAdjacentGrid(Location other) {
        return getManhattanDistance(other) == 1;
    }
    
    /**
     * Check if locations are the same grid cell
     */
    public boolean isSameGrid(Location other) {
        return getGridX() == other.getGridX() && getGridY() == other.getGridY();
    }

    @Override
    public String toString() {
        return "Location(x=" + x + ", y=" + y + ", grid=" + getGridX() + "," + getGridY() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Location)) return false;
        Location loc = (Location) o;
        return Double.compare(loc.x, x) == 0 && Double.compare(loc.y, y) == 0;
    }

    @Override
    public int hashCode() {
        return Double.hashCode(x) * 31 + Double.hashCode(y);
    }
}