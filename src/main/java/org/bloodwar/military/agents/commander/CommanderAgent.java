package org.bloodwar.military.agents.commander;

import jadex.bdiv3.BDIAgentFactory;
import jadex.bdiv3.annotation.*;
import jadex.bdiv3.features.IBDIAgentFeature;
import jadex.bridge.IComponentIdentifier;
import jadex.bridge.IInternalAccess;

import jadex.bridge.service.annotation.OnStart;
import jadex.micro.annotation.Agent;

import org.bloodwar.battle.BattleManager;
import org.bloodwar.battle.TroopInfo;
import org.bloodwar.scenery.Location;
import org.bloodwar.util.GameLogger;

import java.util.List;

@Agent(type=BDIAgentFactory.TYPE)
public class CommanderAgent {
    @Agent
    protected IInternalAccess agent;

    @Belief
    protected String[] orders = {"Attack", "Defend", "Retreat"};

    @Belief
    protected int team;
    
    private static int commanderCounter = 0;

    @Belief
    protected Location position;

    @Belief
    protected IComponentIdentifier[] troopAgents;
    
    // Battlefield awareness beliefs
    @Belief
    protected int enemyCount = 0;
    
    @Belief
    protected double averageAllyHealth = 1.0;
    
    @Belief
    protected boolean enemiesNearby = false;
    
    @Belief
    protected int totalFriendlyStrength = 0;
    
    @Belief
    protected int totalEnemyStrength = 0;
    
    // Cooldown system to prevent order spam
    private long lastOrderTime = 0;
    private String lastOrderIssued = "";
    private static final long ORDER_COOLDOWN_MS = 3000; // 3 second cooldown between same orders

    // Default constructor for Jadex
    public CommanderAgent() {
        // Team will be assigned in @OnStart method
    }


    /**
     * Perception goal - continuously update battlefield awareness
     * Like CleanerWorld's MemorizePositionsPlan
     */
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class UpdateSituationalAwarenessGoal {
        @GoalTargetCondition(beliefs="team")
        public boolean checkTarget() {
            // This goal is NEVER achieved - always keeps updating perception
            return false;
        }
    }
    
    /**
     * Main tactical goal - makes strategic decisions based on battlefield state
     */
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class ManageBattleTactics {
        @GoalTargetCondition(beliefs={"enemyCount", "totalFriendlyStrength"})
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // NEVER achieve this goal while battle is active - keep running tactics continuously
            boolean goalAchieved = !battleActive;
            
            GameLogger.debug("[COMMANDER GOAL] Commander " + team + " ManageBattleTactics: battleActive=" + 
                             battleActive + ", goalAchieved=" + goalAchieved);
            return goalAchieved;
        }
    }
    
    /**
     * Support goal - respond to troops requesting help
     */
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class MaintainTroopMoraleGoal {
        @GoalTargetCondition(beliefs="averageAllyHealth")
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            // Always active during battle to manage morale
            return !battleActive;
        }
    }

    /**
     * Perception plan - continuously updates beliefs about battlefield
     * Similar to CleanerWorld's MemorizePositionsPlan
     */
    @Plan(trigger=@Trigger(goals=UpdateSituationalAwarenessGoal.class))
    public void updateSituationalAwarenessPlan() {
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        List<TroopInfo> enemies = bm.getVisibleEnemies(team);
        
        // Update battlefield awareness beliefs - use setters to trigger Jadex belief updates
        setEnemyCount(enemies.size());
        setTotalFriendlyStrength(calculateTotalStrength(friendlies));
        setTotalEnemyStrength(calculateTotalStrength(enemies));
        
        // Check if enemies are within engagement distance
        boolean nearby = false;
        for (TroopInfo friendly : friendlies) {
            for (TroopInfo enemy : enemies) {
                if (friendly.getPosition().getDistance(enemy.getPosition()) <= 8.0) {
                    nearby = true;
                    break;
                }
            }
            if (nearby) break;
        }
        setEnemiesNearby(nearby);
        
        // Calculate average ally health
        if (!friendlies.isEmpty()) {
            double totalHealth = friendlies.stream()
                .mapToDouble(t -> (double) t.getTroopCount() / 10.0)
                .sum();
            setAverageAllyHealth(totalHealth / friendlies.size());
        }
        
        GameLogger.debug("[PERCEPTION] Commander " + team + ": enemies=" + enemyCount + 
                         ", nearby=" + enemiesNearby + ", strength=" + totalFriendlyStrength + 
                         "/" + totalEnemyStrength + ", health=" + String.format("%.1f%%", averageAllyHealth * 100));
        
        // Small delay to prevent excessive updates
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Main tactical plan - makes decisions about which orders to issue
     * This plan uses beliefs updated by perception plan
     */
    @Plan(trigger=@Trigger(goals=ManageBattleTactics.class))
    public void manageBattleTacticsPlan() {
        GameLogger.debug("[TACTICS] Commander " + team + " making tactical decisions");
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        // Get fresh data from BattleManager as beliefs may not be updated yet
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        List<TroopInfo> enemies = bm.getVisibleEnemies(team);
        int currentEnemyCount = enemies.size();
        int currentFriendlyStrength = calculateTotalStrength(friendlies);
        int currentEnemyStrength = calculateTotalStrength(enemies);
        
        GameLogger.debug("[TACTICS] Commander " + team + ": detected " + currentEnemyCount + 
                         " enemies, strength=" + currentFriendlyStrength + "/" + currentEnemyStrength);
        
        // Make decisions based on current battlefield state
        if (currentEnemyCount == 0) {
            issueOrderToAllTroops("Defend");
            System.out.println("Commander " + team + ": No enemies detected, holding positions.");
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return;
        }
        
        // Check if enemies are nearby
        boolean currentEnemiesNearby = false;
        for (TroopInfo friendly : friendlies) {
            for (TroopInfo enemy : enemies) {
                if (friendly.getPosition().getDistance(enemy.getPosition()) <= 8.0) {
                    currentEnemiesNearby = true;
                    break;
                }
            }
            if (currentEnemiesNearby) break;
        }
        
        if (currentEnemiesNearby) {
            // Enemies close - coordinated attack based on morale
            issueCoordinatedAttack(bm);
        } else {
            // Enemies distant - decide advance or defend based on strength
            if (currentFriendlyStrength >= currentEnemyStrength * 0.8) {
                issueOrderToAllTroops("Advance");
                System.out.println("Commander " + team + ": Advancing (Strength: " + 
                                   currentFriendlyStrength + " vs " + currentEnemyStrength + ")");
            } else {
                issueOrderToAllTroops("Defend");
                System.out.println("Commander " + team + ": Defending (Strength: " + 
                                   currentFriendlyStrength + " vs " + currentEnemyStrength + ")");
            }
        }
        
        // Delay between tactical decisions
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Morale management plan - keeps troops' spirits up
     */
    @Plan(trigger=@Trigger(goals=MaintainTroopMoraleGoal.class))
    public void maintainMoralePlan() {
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        
        // Check for low morale troops
        int lowMoraleCount = 0;
        for (TroopInfo troop : friendlies) {
            if (troop.getMorale() == org.bloodwar.military.types.Enums.Morale.Low || 
                troop.getMorale() == org.bloodwar.military.types.Enums.Morale.Crippled) {
                lowMoraleCount++;
            }
        }
        
        // If many troops have low morale, switch to defensive strategy
        if (lowMoraleCount > friendlies.size() * 0.3) {
            GameLogger.debug("[MORALE] Commander " + team + ": " + lowMoraleCount + 
                             " troops with low morale, adjusting tactics");
            // Pull back low morale troops
            for (TroopInfo troop : friendlies) {
                if (troop.getMorale() == org.bloodwar.military.types.Enums.Morale.Crippled) {
                    bm.setTroopOrder(troop.getTroopId(), "Retreat");
                } else if (troop.getMorale() == org.bloodwar.military.types.Enums.Morale.Low) {
                    bm.setTroopOrder(troop.getTroopId(), "Defend");
                }
            }
        }
        
        // Delay between morale checks
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Coordinated attack - assigns orders based on troop morale
     */
    private void issueCoordinatedAttack(BattleManager bm) {
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        
        int attackers = 0, supporters = 0, defenders = 0;
        
        for (TroopInfo troop : friendlies) {
            switch (troop.getMorale()) {
                case Exalted:
                case High:
                    // High morale troops lead the attack
                    bm.setTroopOrder(troop.getTroopId(), "Attack");
                    attackers++;
                    break;
                case Normal:
                    // Normal morale troops provide support
                    bm.setTroopOrder(troop.getTroopId(), "Advance");
                    supporters++;
                    break;
                case Low:
                    // Low morale troops stay defensive
                    bm.setTroopOrder(troop.getTroopId(), "Defend");
                    defenders++;
                    break;
                case Crippled:
                    // Broken troops retreat
                    bm.setTroopOrder(troop.getTroopId(), "Retreat");
                    defenders++;
                    break;
            }
        }
        
        System.out.println("Commander " + team + ": Coordinated attack - " + 
                           attackers + " attack, " + supporters + " support, " + 
                           defenders + " defend/retreat");
    }


    /**
     * Helper to issue orders to all friendly troops with intelligent cooldown
     */
    private void issueOrderToAllTroops(String order) {
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) return;
        
        long currentTime = System.currentTimeMillis();
        
        // Check cooldown - don't issue same order too frequently
        if (order.equals(lastOrderIssued) && (currentTime - lastOrderTime) < ORDER_COOLDOWN_MS) {
            GameLogger.debug("[COOLDOWN] Commander " + team + ": Skipping duplicate '" + order + 
                             "' order (cooldown active)");
            return; // Skip this order to prevent spam
        }
        
        lastOrderTime = currentTime;
        lastOrderIssued = order;
        
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        GameLogger.commanderOrder(team, order, friendlies.size());
        
        for (TroopInfo troop : friendlies) {
            bm.setTroopOrder(troop.getTroopId(), order);
        }
    }


    
    private int calculateTotalStrength(List<TroopInfo> troops) {
        return troops.stream()
            .mapToInt(troop -> {
                int baseStrength = troop.getTroopCount();
                // Morale significantly affects strength
                double moraleMultiplier = getMoraleMultiplier(troop.getMorale());
                return (int)(baseStrength * (1.0 + moraleMultiplier));
            })
            .sum();
    }
    
    private double getMoraleMultiplier(org.bloodwar.military.types.Enums.Morale morale) {
        switch (morale) {
            case Exalted: return 0.5;
            case High: return 0.25;
            case Normal: return 0.0;
            case Low: return -0.25;
            case Crippled: return -0.5;
            default: return 0.0;
        }
    }



        @OnStart
    public void init() {
        // Alternating team assignment using counter
        synchronized(CommanderAgent.class) {
            this.team = commanderCounter % 2;
            commanderCounter++;
        }
        GameLogger.debug("[COMMANDER INIT] Commander " + team + " starting initialization");
        BattleManager battleManager = BattleManager.getInstance();
        
        // Initialize position on grid
        position = new Location(
            team == 0 ? 0 : 49, // Team 0 starts at left edge, Team 1 at right edge
            20 + (int)(Math.random() * 10) // Random Y position in middle area
        );
        
        GameLogger.debug("[COMMANDER INIT] Commander " + team + " registering with battle manager");
        // Register with battle manager
        battleManager.registerCommander(agent.getId(), team, position);
        
        // Start the battle after a short delay
        try {
            GameLogger.debug("[COMMANDER INIT] Commander " + team + " waiting 1 second before starting battle");
            Thread.sleep(1000); // Give time for all agents to register
            GameLogger.debug("[COMMANDER INIT] Commander " + team + " checking if battle is active: " + battleManager.isBattleActive());
            if (!battleManager.isBattleActive()) {
                GameLogger.debug("[COMMANDER INIT] Commander " + team + " starting battle!");
                battleManager.startBattle();
            } else {
                GameLogger.debug("[COMMANDER INIT] Commander " + team + " battle already active, not starting");
            }
        } catch (InterruptedException e) {
            GameLogger.debug("[COMMANDER INIT] Commander " + team + " interrupted during initialization");
            Thread.currentThread().interrupt();
        }
        GameLogger.debug("[COMMANDER INIT] Commander " + team + " initialization complete");
        
        // Dispatch BDI goals to drive commander behavior
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new UpdateSituationalAwarenessGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new ManageBattleTactics());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new MaintainTroopMoraleGoal());
        GameLogger.debug("[COMMANDER INIT] Commander " + team + " BDI goals dispatched");
    }

    public void setTroopAgents(IComponentIdentifier[] agents) {
        this.troopAgents = agents;
    }
    
    public void setPosition(Location position) {
        this.position = position;
    }
    
    public Location getPosition() {
        return position;
    }
    
    public int getTeam() {
        return team;
    }
    
    // Belief setters to trigger Jadex BDI updates
    public void setEnemyCount(int count) {
        this.enemyCount = count;
    }
    
    public void setAverageAllyHealth(double health) {
        this.averageAllyHealth = health;
    }
    
    public void setEnemiesNearby(boolean nearby) {
        this.enemiesNearby = nearby;
    }
    
    public void setTotalFriendlyStrength(int strength) {
        this.totalFriendlyStrength = strength;
    }
    
    public void setTotalEnemyStrength(int strength) {
        this.totalEnemyStrength = strength;
    }
}