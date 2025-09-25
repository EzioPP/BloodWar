package org.bloodwar.agents;

public abstract class BaseAgent { // made abstract
    private String name;
    private int health;
    private int attackPower;
    private int defense;
    private int morale;
    private int x;
    private int y;

    public int[] getCoords() {
        return new int[]{x, y};
    }

    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        this.health = health;
    }

    public int getAttackPower() {
        return attackPower;
    }

    public void setAttackPower(int attackPower) {
        this.attackPower = attackPower;
    }

    public int getDefense() {
        return defense;
    }

    public void setDefense(int defense) {
        this.defense = defense;
    }

    public int getMorale() {
        return morale;
    }

    public void setMorale(int morale) {
        this.morale = morale;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void takeDamage(int damage) {
        int actualDamage = damage - this.defense;
        if (actualDamage < 0) {
            actualDamage = 0;
        }
        this.health -= actualDamage;
        if (this.health < 0) {
            this.health = 0;
        }
    }

    public void move(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    public boolean isAlive() {
        return this.health > 0;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
