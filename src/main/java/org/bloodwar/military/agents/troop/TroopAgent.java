package org.bloodwar.military.agents.troop;

import jadex.bdiv3.BDIAgentFactory;
import jadex.bdiv3.annotation.*;
import jadex.bdiv3.features.IBDIAgentFeature;
import jadex.bridge.IComponentIdentifier;
import jadex.bridge.IInternalAccess;
import jadex.bridge.fipa.SFipa;
import jadex.bridge.service.annotation.OnStart;
import jadex.micro.annotation.Agent;
import jadex.micro.annotation.AgentMessageArrived;
import org.bloodwar.battle.BattleManager;
import org.bloodwar.battle.TroopInfo;
import org.bloodwar.military.agents.troop.messages.*;
import org.bloodwar.military.types.Enums;
import org.bloodwar.military.types.TroopType;
import org.bloodwar.scenery.Location;
import org.bloodwar.scenery.TerrainType;
import org.bloodwar.scenery.TerrainTile;
import org.bloodwar.util.GameLogger;

import java.util.*;

@Agent(type=BDIAgentFactory.TYPE)
public class TroopAgent {
    @Agent
    protected IInternalAccess agent;

    @Belief
    protected int troopAmount = 10;

    @Belief
    protected Enums.Morale morale = Enums.Morale.Normal;

    @Belief
    protected Location position;

    @Belief
    protected String currentOrder = "Idle";
    
    @Belief
    protected int team;
    
    // Terrain awareness beliefs
    @Belief
    protected TerrainType currentTerrain = TerrainType.PLAINS;
    
    @Belief
    protected TerrainTile nearestHill = null; // For seeking high ground
    
    @Belief
    protected TerrainTile nearestCover = null; // For seeking cover (forest)
    
    @Belief
    protected boolean onAdvantagousTerrain = false; // Quick check for tactical advantage
    
    // Agent-to-Agent Communication beliefs
    @Belief
    protected List<IComponentIdentifier> nearbyAllies = new ArrayList<>();
    
    @Belief
    protected Map<IComponentIdentifier, String> allyStatuses = new HashMap<>();
    
    @Belief
    protected List<IComponentIdentifier> squadMembers = new ArrayList<>();
    
    @Belief
    protected IComponentIdentifier squadLeader = null; // null if no squad or self is leader
    
    @Belief
    protected Map<IComponentIdentifier, Location> reportedEnemyPositions = new HashMap<>();
    
    @Belief
    protected List<IComponentIdentifier> helpRequests = new ArrayList<>();
    
    private static int agentCounter = 0;
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class SurviveGoal {
        @GoalTargetCondition(beliefs={"troopAmount", "morale"})
        public boolean checkTarget() {
            String troopName = agent.getId().getName();
            BattleManager bm = BattleManager.getInstance();
            boolean dead = troopAmount <= 0;
            boolean crippled = morale == Enums.Morale.Crippled;
            boolean battleActive = (bm != null && bm.isBattleActive());
            // Goal is achieved only when troop is dead, crippled, or battle ends
            // While battle is active and troop is alive/healthy, goal is NOT achieved
            boolean goalAchieved = dead || crippled || !battleActive;
            
            GameLogger.debug("[ " + troopName + " SurviveGoal check: troops=" + troopAmount + 
                             ", morale=" + morale + ", battleActive=" + battleActive + 
                             ", goalAchieved=" + goalAchieved);
            
            return goalAchieved;
        }
    }

    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class FollowOrdersGoal {
        @GoalTargetCondition(beliefs={"currentOrder", "troopAmount"})
        public boolean checkTarget() {
            String troopName = agent.getId().getName();
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            boolean troopAlive = troopAmount > 0;
            
            // Return FALSE when we want the plan to execute (goal NOT achieved)
            // Return TRUE when we want the plan to stop (goal achieved)
            
            // We want the executeOrderPlan to run when:
            // 1. Battle is active AND troop is alive AND has a non-idle order
            boolean shouldExecutePlan = battleActive && troopAlive && !currentOrder.equals("Idle");
            
            GameLogger.debug("[ " + troopName + " FollowOrdersGoal check: currentOrder=" + currentOrder + 
                             ", battleActive=" + battleActive + ", troopAlive=" + troopAlive + 
                             ", shouldExecutePlan=" + shouldExecutePlan + ", returning=" + !shouldExecutePlan);
            
            // Return the OPPOSITE of shouldExecutePlan
            // If shouldExecutePlan=true, return false (goal not achieved, keep running plan)
            // If shouldExecutePlan=false, return true (goal achieved, stop plan)
            return !shouldExecutePlan;
        }
    }

    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class SelfPreservationGoal {
        @GoalTargetCondition(beliefs={"morale", "troopAmount"})
        public boolean checkTarget() {
            String troopName = agent.getId().getName();
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Higher priority when morale is low and battle is active
            double priority;
            switch(morale) {
                case Crippled:
                    priority = 1.0;   // Highest priority
                    break;
                case Low:
                    priority = 0.7;
                    break;
                case Normal:
                    priority = 0.3;
                    break;
                case High:
                    priority = 0.1;
                    break;
                case Exalted:
                    priority = 0.0;   // No self-preservation
                    break;
                default:
                    priority = 0.3;
                    break;
            }
            
            // Goal is NOT achieved (active) when morale is low and battle is active and troops alive
            boolean goalAchieved = !(priority > 0.5 && battleActive && troopAmount > 0);
            
            GameLogger.debug("[ " + troopName + " SelfPreservationGoal check: morale=" + morale + 
                             ", priority=" + priority + ", battleActive=" + battleActive + 
                             ", goalAchieved=" + goalAchieved);
            
            return goalAchieved;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never)
    public class HeroicActionGoal {
        @GoalTargetCondition(beliefs="morale")
        public boolean checkTarget() {
            String troopName = agent.getId().getName();
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Only active at exalted morale during battle
            boolean goalAchieved = !(morale == Enums.Morale.Exalted && battleActive);
            
            GameLogger.debug("[ " + troopName + " HeroicActionGoal check: morale=" + morale + 
                             ", battleActive=" + battleActive + 
                             ", goalAchieved=" + goalAchieved);
            
            return goalAchieved;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class MaintainFormationGoal {
        @GoalTargetCondition(beliefs={"morale", "position"})
        public boolean checkTarget() {
            String troopName = agent.getId().getName();
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Broken morale troops abandon formation
            if (morale == Enums.Morale.Crippled) {
                return true; // Goal achieved (abandon formation)
            }
            
            // Goal NOT achieved when battle is active and we should maintain formation
            boolean goalAchieved = !battleActive;
            
            GameLogger.debug("[ " + troopName + " MaintainFormationGoal check: morale=" + morale + 
                             ", battleActive=" + battleActive + 
                             ", goalAchieved=" + goalAchieved);
            
            return goalAchieved;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never)
    public class RequestSupportGoal {
        @GoalTargetCondition(beliefs={"morale", "troopAmount"})
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            double healthPercent = (double) troopAmount / 10.0;
            
            // Request support when heavily damaged or crippled morale
            boolean needsSupport = battleActive && (healthPercent < 0.3 || morale == Enums.Morale.Crippled);
            
            // Goal NOT achieved when we need support
            return !needsSupport;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class UpdateTerrainAwarenessGoal {
        @GoalTargetCondition(beliefs="position")
        public boolean checkTarget() {
            // Never achieved - always update terrain awareness
            return false;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class SeekHighGroundGoal {
        @GoalTargetCondition(beliefs={"currentTerrain", "nearestHill", "currentOrder"})
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Seek high ground when:
            // 1. Battle is active
            // 2. Not already on hill
            // 3. Current order is Attack or Advance (offensive)
            // 4. There's a hill nearby
            boolean shouldSeekHighGround = battleActive && 
                                           currentTerrain != TerrainType.HILL &&
                                           (currentOrder.equals("Attack") || currentOrder.equals("Advance")) &&
                                           nearestHill != null &&
                                           morale != Enums.Morale.Crippled; // Don't seek if broken
            
            return !shouldSeekHighGround;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class SeekCoverGoal {
        @GoalTargetCondition(beliefs={"currentTerrain", "nearestCover", "morale", "troopAmount"})
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            double healthPercent = (double) troopAmount / 10.0;
            
            // Seek cover when:
            // 1. Battle is active
            // 2. Not already in forest
            // 3. Low morale OR low health
            // 4. There's forest nearby
            boolean shouldSeekCover = battleActive &&
                                      currentTerrain != TerrainType.FOREST &&
                                      (morale == Enums.Morale.Low || morale == Enums.Morale.Crippled || healthPercent < 0.4) &&
                                      nearestCover != null;
            
            return !shouldSeekCover;
        }
    }
    
    // ========== AGENT COMMUNICATION GOALS ==========
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class MaintainSquadCohesionGoal {
        @GoalTargetCondition(beliefs={"nearbyAllies", "squadMembers"})
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Goal is NOT achieved when battle is active and we have too few squad members
            boolean needsSquad = battleActive && squadMembers.size() < 3;
            
            return !needsSquad;
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class ShareIntelligenceGoal {
        @GoalTargetCondition(beliefs="nearbyAllies")
        public boolean checkTarget() {
            BattleManager bm = BattleManager.getInstance();
            boolean battleActive = (bm != null && bm.isBattleActive());
            
            // Always share intelligence during battle if we have allies
            return !(battleActive && !nearbyAllies.isEmpty());
        }
    }
    
    @Goal(excludemode=ExcludeMode.Never, recur=true)
    public class RespondToAlliesGoal {
        @GoalTargetCondition(beliefs="helpRequests")
        public boolean checkTarget() {
            // Goal NOT achieved when there are pending help requests
            return helpRequests.isEmpty();
        }
    }

    @Plan(trigger=@Trigger(goals=FollowOrdersGoal.class))
    public void executeOrderPlan() {
        executeCurrentOrder();
    }
    
    private void executeCurrentOrder() {
        GameLogger.debug("[ " + agent.getId().getName() + " ExecuteCurrentOrder starting execution");
        
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            GameLogger.debug("[ " + agent.getId().getName() + " ExecuteOrderPlan: Battle not active, skipping execution");
            return;
        }
        
        if (troopAmount <= 0) {
            GameLogger.debug("[ " + agent.getId().getName() + " ExecuteOrderPlan: No troops remaining, cannot execute order");
            return;
        }
        
        GameLogger.debug("[ " + agent.getId().getName() + " ExecuteOrderPlan: Processing order '" + currentOrder + "'");
        
        String troopName = agent.getId().getName();
        
        // Check obedience based on morale before executing
        if (!checkMoraleObedience()) {
            GameLogger.debug("[ " + troopName + " refusing to obey order due to low morale!");
            handleDisobedience(troopName);
            return;
        }
        
        switch (currentOrder) {
            case "Attack":
                attack(troopName);
                break;
            case "Advance":
                advance(troopName);
                break;
            case "Defend":
                defend(troopName);
                break;
            case "Retreat":
                retreat(troopName);
                break;
            case "Idle":
            default:
                GameLogger.debug("[ " + troopName + " has no orders or idle, staying in position");
                break;
        }
        
        GameLogger.debug("[ " + agent.getId().getName() + " ExecuteCurrentOrder execution completed");
    }
    
    @Plan(trigger=@Trigger(goals=SelfPreservationGoal.class))
    public void selfPreservationPlan() {
        String troopName = agent.getId().getName();
        GameLogger.debug("[ " + troopName + " prioritizing self-preservation due to low morale: " + morale);
        
        switch(morale) {
            case Crippled:
                // Panic behaviors - desertion or hiding
                if (Math.random() < 0.3) {
                    desert(troopName);
                } else {
                    hideAndDefend(troopName);
                }
                break;
            case Low:
                // Reluctant compliance - delay execution or request support
                delayExecution(troopName);
                break;
            case Normal:
            case High:
            case Exalted:
            default:
                // These morale levels shouldn't trigger self-preservation, but handle gracefully
                GameLogger.debug("[ " + troopName + " self-preservation plan triggered unexpectedly with morale: " + morale);
                break;
        }
        
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=HeroicActionGoal.class))
    public void heroicActionPlan() {
        String troopName = agent.getId().getName();
        GameLogger.debug("[ " + troopName + " taking heroic action with exalted morale!");
        
        // Heroic troops take initiative beyond orders
        executeHeroicCharge(troopName);
        inspireSurroundingTroops(troopName);
        
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Plan(trigger=@Trigger(goals=MaintainFormationGoal.class))
    public void maintainFormationPlan() {
        String troopName = agent.getId().getName();
        GameLogger.debug("[ " + troopName + " maintaining formation discipline");
        
        // Check if we need to adjust position for formation
        BattleManager bm = BattleManager.getInstance();
        if (bm != null) {
            List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
            if (friendlies.size() > 1) {
                // Simple formation logic - stay near friendlies
                adjustFormationPosition(troopName, friendlies);
            }
        }
        
        try {
            Thread.sleep(400);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=RequestSupportGoal.class))
    public void requestSupportPlan() {
        String troopName = agent.getId().getName();
        GameLogger.debug("[SUPPORT REQUEST] " + troopName + " requesting commander support! Health: " + 
                         troopAmount + "/10, Morale: " + morale);
        
        // In a full implementation, this would send a message to the commander
        // For now, just log the request
        System.out.println("🆘 " + troopName + " (Team " + team + ") requesting support! " +
                           "Health: " + troopAmount + "/10, Morale: " + morale);
        
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=UpdateTerrainAwarenessGoal.class))
    public void updateTerrainAwarenessPlan() {
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        // Get current position from battle manager
        Location currentPos = getCurrentPositionFromBattleManager(bm);
        if (currentPos == null) {
            return;
        }
        
        // Update current terrain belief
        TerrainType terrain = bm.getTerrainAt(currentPos);
        if (terrain != currentTerrain) {
            GameLogger.debug("[TERRAIN] " + agent.getId().getName() + " now on " + terrain);
            setCurrentTerrain(terrain);
        }
        
        // Check if on advantageous terrain
        setOnAdvantagousTerrain(terrain.isAdvantageous());
        
        // Find nearest hill for high ground
        TerrainTile hill = bm.findNearestTerrain(currentPos, TerrainType.HILL);
        setNearestHill(hill);
        
        // Find nearest forest for cover
        TerrainTile forest = bm.findNearestTerrain(currentPos, TerrainType.FOREST);
        setNearestCover(forest);
        
        // Small delay to prevent excessive updates
        try {
            Thread.sleep(800);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=SeekHighGroundGoal.class))
    public void seekHighGroundPlan() {
        String troopName = agent.getId().getName();
        BattleManager bm = BattleManager.getInstance();
        
        if (nearestHill == null) {
            return;
        }
        
        Location currentPos = getCurrentPositionFromBattleManager(bm);
        if (currentPos == null) {
            return;
        }
        
        Location hillPos = nearestHill.getLocation();
        int distance = currentPos.getManhattanDistance(hillPos);
        
        // Only move toward hill if it's reasonably close (within 15 cells)
        if (distance <= 15) {
            GameLogger.debug("[TERRAIN TACTICS] " + troopName + " seeking high ground at " + hillPos + 
                             " (distance: " + distance + ")");
            System.out.println("⛰️  " + troopName + " (Team " + team + ") maneuvering to high ground!");
            
            // Move toward the hill
            Location newPos = currentPos.moveTowardGrid(hillPos);
            if (!currentPos.isSameGrid(newPos)) {
                bm.moveTroop(agent.getId(), newPos);
            }
        }
        
        try {
            Thread.sleep(600);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=SeekCoverGoal.class))
    public void seekCoverPlan() {
        String troopName = agent.getId().getName();
        BattleManager bm = BattleManager.getInstance();
        
        if (nearestCover == null) {
            return;
        }
        
        Location currentPos = getCurrentPositionFromBattleManager(bm);
        if (currentPos == null) {
            return;
        }
        
        Location coverPos = nearestCover.getLocation();
        int distance = currentPos.getManhattanDistance(coverPos);
        
        // Only move toward cover if it's reasonably close (within 10 cells)
        if (distance <= 10) {
            GameLogger.debug("[TERRAIN TACTICS] " + troopName + " seeking cover at " + coverPos + 
                             " (distance: " + distance + ")");
            System.out.println("🌲 " + troopName + " (Team " + team + ") taking cover in forest!");
            
            // Move toward the forest
            Location newPos = currentPos.moveTowardGrid(coverPos);
            if (!currentPos.isSameGrid(newPos)) {
                bm.moveTroop(agent.getId(), newPos);
            }
        }
        
        try {
            Thread.sleep(600);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    // ========== AGENT COMMUNICATION PLANS ==========
    
    @Plan(trigger=@Trigger(goals=MaintainSquadCohesionGoal.class))
    public void maintainSquadCohesionPlan() {
        String troopName = agent.getId().getName();
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        // Update nearby allies list
        updateNearbyAllies(bm);
        
        // If we don't have enough squad members, try to recruit
        if (squadMembers.size() < 3 && !nearbyAllies.isEmpty()) {
            GameLogger.debug("[SQUAD] " + troopName + " seeking to form squad");
            
            for (IComponentIdentifier ally : nearbyAllies) {
                if (!squadMembers.contains(ally) && squadMembers.size() < 5) {
                    sendSquadInvitation(ally);
                }
            }
            
            if (!squadMembers.isEmpty()) {
                System.out.println("🤝 " + troopName + " (Team " + team + ") forming squad with " + 
                                   squadMembers.size() + " members");
            }
        }
        
        try {
            Thread.sleep(2000); // Check every 2 seconds
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=ShareIntelligenceGoal.class))
    public void shareIntelligencePlan() {
        String troopName = agent.getId().getName();
        BattleManager bm = BattleManager.getInstance();
        if (bm == null || !bm.isBattleActive()) {
            return;
        }
        
        // Update nearby allies
        updateNearbyAllies(bm);
        
        if (nearbyAllies.isEmpty()) {
            return;
        }
        
        // Check for nearby enemies and share information
        List<TroopInfo> enemies = bm.getVisibleEnemies(team);
        Location currentPos = getCurrentPositionFromBattleManager(bm);
        
        if (currentPos != null) {
            for (TroopInfo enemy : enemies) {
                int distance = currentPos.getManhattanDistance(enemy.getPosition());
                
                // If enemy is close, broadcast to allies
                if (distance <= 8) {
                    broadcastEnemyPosition(enemy.getTroopId(), enemy.getPosition(), enemy.getTroopCount());
                    break; // Only broadcast one enemy per cycle to avoid spam
                }
            }
        }
        
        // Check if we need help
        double healthPercent = (double) troopAmount / 10.0;
        if (healthPercent < 0.4 || morale == Enums.Morale.Crippled) {
            callForHelp("Low health or morale");
        }
        
        try {
            Thread.sleep(1500); // Share intel every 1.5 seconds
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    @Plan(trigger=@Trigger(goals=RespondToAlliesGoal.class))
    public void respondToAlliesPlan() {
        if (helpRequests.isEmpty()) {
            return;
        }
        
        // Process first help request
        IComponentIdentifier allyInNeed = helpRequests.get(0);
        GameLogger.debug("[ALLY SUPPORT] " + agent.getId().getName() + 
                         " prioritizing support for " + allyInNeed.getName());
        
        // Move toward the ally (already handled in handleHelpRequest)
        // This plan just tracks that we're actively responding
        
        try {
            Thread.sleep(1000);
            // Remove from queue after attempting to help
            helpRequests.remove(0);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Update the list of nearby allies
     */
    private void updateNearbyAllies(BattleManager bm) {
        List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
        nearbyAllies.clear();
        
        Location currentPos = getCurrentPositionFromBattleManager(bm);
        if (currentPos == null) {
            return;
        }
        
        for (TroopInfo friendly : friendlies) {
            if (!friendly.getTroopId().equals(agent.getId())) {
                int distance = currentPos.getManhattanDistance(friendly.getPosition());
                if (distance <= 12) { // Consider allies within 12 cells as nearby
                    nearbyAllies.add(friendly.getTroopId());
                }
            }
        }
    }
    
    private void attack(String troopName) {
        BattleManager battleManager = BattleManager.getInstance();
        
        // Get current position from BattleManager (the authoritative source)
        Location currentPos = getCurrentPositionFromBattleManager(battleManager);
        if (currentPos == null) {
            GameLogger.debug("[ " + troopName + " cannot get current position from battle manager");
            return;
        }
        
        GameLogger.debug("[ " + troopName + " attacking! Current position: " + currentPos);
        
        // Check if there are enemies within combat range (5 grid cells)
        List<TroopInfo> enemies = battleManager.getVisibleEnemies(team);
        
        boolean enemyInRange = false;
        for (TroopInfo enemy : enemies) {
            int gridDistance = currentPos.getManhattanDistance(enemy.getPosition());
            if (gridDistance <= 5) { // Combat range in grid cells
                enemyInRange = true;
                break;
            }
        }
        
        if (!enemyInRange) {
            GameLogger.debug("[ " + troopName + " cannot attack - no enemies within range (5 grid cells), advancing instead");
            advance(troopName); // Auto-advance when ordered to attack but too far
            return;
        }

        // Find the nearest enemy to attack
        TroopInfo nearestEnemy = null;
        int nearestDistance = Integer.MAX_VALUE;
        
        for (TroopInfo enemy : enemies) {
            int gridDistance = currentPos.getManhattanDistance(enemy.getPosition());
            if (gridDistance <= 10 && gridDistance < nearestDistance) {
                nearestEnemy = enemy;
                nearestDistance = gridDistance;
            }
        }
        
        if (nearestEnemy != null) {
            GameLogger.debug("[COMBAT " + troopName + " attacking " + nearestEnemy.getTroopId().getName() + 
                             " at grid distance " + nearestDistance + " cells!");
            
            // Simulate combat - reduce enemy troop count
            battleManager.simulateCombat(agent.getId(), nearestEnemy.getTroopId());
        } else {
            GameLogger.debug("[ " + troopName + " no valid target found");
        }
    }

    private void advance(String troopName) {
        BattleManager battleManager = BattleManager.getInstance();
        
        // Get current position from BattleManager (the authoritative source)
        Location currentPos = getCurrentPositionFromBattleManager(battleManager);
        if (currentPos == null) {
            GameLogger.debug("[ " + troopName + " cannot get current position from battle manager");
            return;
        }
        
        GameLogger.debug("[ " + troopName + " advancing toward enemies! Current position: " + currentPos);
        
        List<TroopInfo> enemies = battleManager.getVisibleEnemies(team);
        
        if (enemies.isEmpty()) {
            GameLogger.debug("[ " + troopName + " no enemies visible - holding position");
            return;
        }
        
        // Find the nearest enemy
        TroopInfo nearestEnemy = null;
        int minDistance = Integer.MAX_VALUE;
        
        for (TroopInfo enemy : enemies) {
            int gridDistance = currentPos.getManhattanDistance(enemy.getPosition());
            if (gridDistance < minDistance) {
                minDistance = gridDistance;
                nearestEnemy = enemy;
            }
        }
        
        if (nearestEnemy != null) {
            // Use grid-based movement toward the enemy
            Location enemyPos = nearestEnemy.getPosition();
            Location newPos = currentPos.moveTowardGrid(enemyPos);
            
            // Only move if we're not already at the target grid position
            if (!currentPos.isSameGrid(newPos)) {
                int distance = currentPos.getManhattanDistance(enemyPos);
                GameLogger.debug("[ " + troopName + " advancing toward " + nearestEnemy.getTroopId().getName() + 
                                 " at " + enemyPos + ", moving from " + currentPos + " to: " + newPos + " (grid distance: " + distance + ")");
                battleManager.moveTroop(agent.getId(), newPos);
            } else {
                GameLogger.debug("[ " + troopName + " already at target grid position");
            }
        }
    }
    
    private Location getCurrentPositionFromBattleManager(BattleManager battleManager) {
        List<TroopInfo> friendlies = battleManager.getFriendlyTroops(team);
        for (TroopInfo troop : friendlies) {
            if (troop.getTroopId().equals(agent.getId())) {
                return troop.getPosition();
            }
        }
        return null; // Troop not found in battle manager
    }

    private void defend(String troopName) {
        GameLogger.debug("[ " + troopName + " defending position: " + position);
    }

    private void retreat(String troopName) {
        BattleManager battleManager = BattleManager.getInstance();
        Location currentPos = getCurrentPositionFromBattleManager(battleManager);
        if (currentPos == null) {
            GameLogger.debug("[ " + troopName + " cannot get current position for retreat");
            return;
        }
        
        GameLogger.debug("[ " + troopName + " retreating! Current position: " + currentPos);
        
        // Retreat toward own starting side (team 0 retreats west, team 1 retreats east)
        int retreatDirection = (team == 0) ? 3 : 1; // 3=West, 1=East
        Location newPos = currentPos.getAdjacentGridPosition(retreatDirection);
        
        GameLogger.debug("[ " + troopName + " requesting retreat to: " + newPos);
        battleManager.moveTroop(agent.getId(), newPos);
    }

    private void desert(String troopName) {
        GameLogger.debug("[ " + troopName + " LOW MORALE! Troops deserting!");
        setTroopAmount(0);
    }
    
    // Morale-based action methods
    private boolean checkMoraleObedience() {
        double obedienceChance;
        switch(morale) {
            case Exalted:
                obedienceChance = 0.95; // 95% obedience
                break;
            case High:
                obedienceChance = 0.85; // 85% obedience
                break;
            case Normal:
                obedienceChance = 0.90; // 90% obedience (increased for demo)
                break;
            case Low:
                obedienceChance = 0.45; // 45% obedience
                break;
            case Crippled:
                obedienceChance = 0.15; // 15% obedience
                break;
            default:
                obedienceChance = 0.75; // Default to normal
                break;
        }
        return Math.random() < obedienceChance;
    }
    
    private void handleDisobedience(String troopName) {
        switch(morale) {
            case Crippled:
                if (Math.random() < 0.3) {
                    desert(troopName); // Desertion
                } else {
                    hideAndDefend(troopName); // Turtle up
                }
                break;
            case Low:
                delayExecution(troopName); // Execute poorly/late
                break;
            default:
                GameLogger.debug("[ " + troopName + " ignoring orders due to morale: " + morale);
                break;
        }
    }
    
    private void hideAndDefend(String troopName) {
        GameLogger.moraleAction(troopName, "Tomando posição defensiva devido à moral baixa");
        defend(troopName);
    }
    
    private void delayExecution(String troopName) {
        GameLogger.moraleAction(troopName, "Hesitando devido à moral baixa - execução atrasada");
        try {
            Thread.sleep(500); // Delay action execution
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    private void executeHeroicCharge(String troopName) {
        GameLogger.heroicAction(troopName, "Liderando uma carga heroica!");
        // Enhanced attack with morale bonus
        attack(troopName);
        // Heroic troops move more aggressively
        BattleManager battleManager = BattleManager.getInstance();
        List<TroopInfo> enemies = battleManager.getVisibleEnemies(team);
        if (!enemies.isEmpty()) {
            advance(troopName); // Take initiative to advance toward enemies
        }
    }
    
    private void inspireSurroundingTroops(String troopName) {
        GameLogger.heroicAction(troopName, "Inspirando tropas próximas!");
        // Note: This would require BattleManager to have a boostNearbyTroopMorale method
        // For now, just print the inspiration effect
        GameLogger.heroicAction(troopName, "Aumentando moral das tropas aliadas próximas!");
    }
    
    private void adjustFormationPosition(String troopName, List<TroopInfo> friendlies) {
        GameLogger.debug("[FORMATION ACTION " + troopName + " adjusting position to maintain formation");
        
        if (friendlies.isEmpty()) return;
        
        // Find center of friendly formation
        double avgX = 0, avgY = 0;
        int count = 0;
        
        for (TroopInfo friendly : friendlies) {
            if (!friendly.getTroopId().equals(agent.getId())) { // Don't include self
                avgX += friendly.getPosition().getX();
                avgY += friendly.getPosition().getY();
                count++;
            }
        }
        
        if (count > 0) {
            avgX /= count;
            avgY /= count;
            
            // Get current position from battle manager
            BattleManager battleManager = BattleManager.getInstance();
            Location currentPos = getCurrentPositionFromBattleManager(battleManager);
            if (currentPos == null) return;
            
            // Create target formation center as grid location
            Location formationCenter = new Location((int) Math.round(avgX), (int) Math.round(avgY));
            
            // Only adjust if we're far from formation (more than 2 grid cells)
            int distance = currentPos.getManhattanDistance(formationCenter);
            if (distance > 2) {
                Location newPos = currentPos.moveTowardGrid(formationCenter);
                GameLogger.debug("[FORMATION ACTION " + troopName + " moving to maintain formation: " + newPos + 
                                 " (distance to center: " + distance + ")");
                battleManager.moveTroop(agent.getId(), newPos);
            }
        }
    }

    @OnStart
    public void body() {
        // Alternating team assignment using counter
        synchronized(TroopAgent.class) {
            this.team = agentCounter % 2;
            agentCounter++;
        }
        
        // Randomly select troop type
        TroopType[] types = TroopType.values();
        TroopType troopType = types[new Random().nextInt(types.length)];
        
        // Grid-based starting positions: Team 0 on left side, Team 1 on right side
        int startX = (team == 0) ? (int)(Math.random() * 5) + 2 : (int)(Math.random() * 5) + 43; // Teams separated
        int startY = (int)(Math.random() * 20) + 10; // Random Y in middle area
        this.position = new Location(startX, startY);
        
        GameLogger.debug("[ TroopAgent created - assigned to team " + this.team + " as " + troopType + " at grid position " + position);
        
        System.out.println(troopType.getIcon() + " " + troopType + " Agent started: " + agent.getId().getName() + " (Team " + team + ")");
        
        BattleManager battleManager = BattleManager.getInstance();
        if (battleManager != null) {
            battleManager.registerTroop(agent.getId(), team, position, troopAmount, morale, this, troopType);
        }
        
        startOrderUpdater();
        
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new SurviveGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new FollowOrdersGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new SelfPreservationGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new HeroicActionGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new MaintainFormationGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new RequestSupportGoal());
        
        // Terrain awareness goals
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new UpdateTerrainAwarenessGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new SeekHighGroundGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new SeekCoverGoal());
        
        // Agent communication goals
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new MaintainSquadCohesionGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new ShareIntelligenceGoal());
        agent.getFeature(IBDIAgentFeature.class).dispatchTopLevelGoal(new RespondToAlliesGoal());
    }
    
    private void startOrderUpdater() {
        Thread orderChecker = new Thread(() -> {
            int pollCount = 0;
            while (true) {
                try {
                    pollCount++;
                    if (pollCount % 25 == 1) { // Print every 5 seconds (25 * 200ms)
                        GameLogger.debug("[ " + agent.getId().getName() + " checking for orders (poll #" + pollCount + ")");
                    }
                    BattleManager bm = BattleManager.getInstance();
                    if (bm != null && bm.isBattleActive()) {
                        String newOrder = bm.getTroopOrder(agent.getId());
                        if (!newOrder.equals(currentOrder)) {
                            GameLogger.debug("[ORDER UPDATE] " + agent.getId().getName() + " received new order: " + newOrder);
                            // Update belief properly through Jadex system to trigger plan
                            setCurrentOrder(newOrder);
                            GameLogger.debug("[ORDER UPDATE] " + agent.getId().getName() + " currentOrder belief updated to: " + currentOrder);
                        }
                        
                        // Execute current order every few polling cycles during battle
                        if (pollCount % 10 == 0 && !currentOrder.equals("Idle")) { // Every 2 seconds
                            GameLogger.debug("[CONTINUOUS EXECUTION] " + agent.getId().getName() + " executing current order: " + currentOrder);
                            executeCurrentOrder();
                        }
                    } else {
                        // Add debug to see if BattleManager is available
                        if (bm == null) {
                            GameLogger.debug("[ " + agent.getId().getName() + " BattleManager not available");
                        }
                    }
                    Thread.sleep(200); // Check more frequently
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    System.err.println("[ORDER UPDATE ERROR] " + agent.getId().getName() + ": " + e.getMessage());
                }
            }
        });
        orderChecker.setDaemon(true);
        orderChecker.start();
    }

    public void receiveOrder(String order) {
        setCurrentOrder(order);
        GameLogger.orderReceived(agent.getId().getName(), team, order);
        GameLogger.debug("Troop " + agent.getId().getName() + " received order: " + order);
    }

    public void setTroopAmount(int troopAmount) {
        this.troopAmount = troopAmount;
    }

    /**
     * Called by BattleManager to notify the agent of casualties taken in combat
     */
    public void takeCasualties(int casualties) {
        int newTroopAmount = Math.max(0, this.troopAmount - casualties);
        GameLogger.debug("[ " + agent.getId().getName() + " taking " + casualties + 
                         " casualties: " + this.troopAmount + " -> " + newTroopAmount);
        setTroopAmount(newTroopAmount);
        
        // Morale impact from casualties
        if (casualties > 0 && newTroopAmount > 0) {
            // Decrease morale when taking casualties (unless completely eliminated)
            decreaseMoraleFromCasualties();
        }
    }
    
    /**
     * Called by BattleManager to notify the agent of morale changes from combat
     */
    public void updateMoraleFromCombat(Enums.Morale newMorale) {
        GameLogger.debug("[ " + agent.getId().getName() + " morale updated from combat: " + 
                         this.morale + " -> " + newMorale);
        setMorale(newMorale);
    }
    
    private void decreaseMoraleFromCasualties() {
        Enums.Morale newMorale;
        switch (morale) {
            case Exalted:
                newMorale = Enums.Morale.High;
                break;
            case High:
                newMorale = Enums.Morale.Normal;
                break;
            case Normal:
                newMorale = Enums.Morale.Low;
                break;
            case Low:
                newMorale = Enums.Morale.Crippled;
                break;
            case Crippled:
            default:
                newMorale = morale; // Already at minimum
                break;
        }
        if (newMorale != morale) {
            GameLogger.debug("[ " + agent.getId().getName() + " morale decreased due to casualties: " + 
                             morale + " -> " + newMorale);
            setMorale(newMorale);
        }
    }

    public void setMorale(Enums.Morale morale) {
        this.morale = morale;
    }

    public void setCurrentOrder(String newOrder) {
        if (!newOrder.equals(this.currentOrder)) {
            GameLogger.debug("[ " + agent.getId().getName() + " updating currentOrder belief from '" + this.currentOrder + "' to '" + newOrder + "'");
            this.currentOrder = newOrder;
        }
    }

    public void setPosition(Location position) {
        this.position = position;
    }
    
    // Terrain belief setters
    public void setCurrentTerrain(TerrainType terrain) {
        this.currentTerrain = terrain;
    }
    
    public void setNearestHill(TerrainTile hill) {
        this.nearestHill = hill;
    }
    
    public void setNearestCover(TerrainTile cover) {
        this.nearestCover = cover;
    }
    
    public void setOnAdvantagousTerrain(boolean onAdvantage) {
        this.onAdvantagousTerrain = onAdvantage;
    }

    public int getTroopAmount() {
        return troopAmount;
    }

    public Enums.Morale getMorale() {
        return morale;
    }

    public String getCurrentOrder() {
        return currentOrder;
    }
    
    public Location getPosition() {
        return position;
    }
    
    public int getTeam() {
        return team;
    }
    
    // ========== AGENT-TO-AGENT COMMUNICATION METHODS ==========
    
    /**
     * Message arrival handler - processes all incoming messages
     */
    @AgentMessageArrived
    public void handleIncomingMessage(Map<String, Object> msg, String messageType) {
        if (msg == null || messageType == null) {
            return;
        }
        
        Object content = msg.get(SFipa.CONTENT);
        if (!(content instanceof TroopMessage)) {
            return;
        }
        
        TroopMessage message = (TroopMessage) content;
        String type = message.getMessageType();
        
        GameLogger.debug("[MESSAGE] " + agent.getId().getName() + " received " + type + 
                         " from " + message.getSender().getName());
        
        switch (type) {
            case "SQUAD_INVITE":
                handleSquadInvite((SquadInviteMessage) message);
                break;
            case "NEED_HELP":
                handleHelpRequest((HelpRequestMessage) message);
                break;
            case "RALLY_POINT":
                handleRallyPoint((RallyPointMessage) message);
                break;
            case "ENEMY_SPOTTED":
                handleEnemySpotted((EnemySpottedMessage) message);
                break;
            default:
                GameLogger.debug("[MESSAGE] Unknown message type: " + type);
                break;
        }
    }
    
    /**
     * Send a squad invitation to a nearby troop
     */
    private void sendSquadInvitation(IComponentIdentifier target) {
        SquadInviteMessage message = new SquadInviteMessage(
            agent.getId(), 
            position, 
            squadLeader == null || squadLeader.equals(agent.getId())
        );
        sendMessage(target, message);
    }
    
    /**
     * Broadcast a call for help to all nearby allies
     */
    private void callForHelp(String reason) {
        double healthPercent = (double) troopAmount / 10.0;
        HelpRequestMessage message = new HelpRequestMessage(
            agent.getId(),
            position,
            healthPercent,
            morale,
            reason
        );
        
        // Send to all nearby allies
        for (IComponentIdentifier ally : nearbyAllies) {
            sendMessage(ally, message);
        }
        
        System.out.println("🆘 " + agent.getId().getName() + " (Team " + team + ") calling for help: " + reason);
        GameLogger.debug("[HELP] " + agent.getId().getName() + " broadcasting help request: " + reason);
    }
    
    /**
     * Send rally point to squad members
     */
    private void sendRallyPoint(Location rallyPoint, String purpose) {
        RallyPointMessage message = new RallyPointMessage(agent.getId(), rallyPoint, purpose);
        
        for (IComponentIdentifier squadMember : squadMembers) {
            if (!squadMember.equals(agent.getId())) {
                sendMessage(squadMember, message);
            }
        }
        
        GameLogger.debug("[RALLY] " + agent.getId().getName() + " sent rally point: " + purpose);
    }
    
    /**
     * Broadcast spotted enemy to nearby allies
     */
    private void broadcastEnemyPosition(IComponentIdentifier enemyId, Location enemyPos, int strength) {
        EnemySpottedMessage message = new EnemySpottedMessage(
            agent.getId(),
            enemyId,
            enemyPos,
            strength
        );
        
        // Send to all nearby allies
        for (IComponentIdentifier ally : nearbyAllies) {
            sendMessage(ally, message);
        }
        
        System.out.println("👁️  " + agent.getId().getName() + " (Team " + team + ") spotted enemy at " + enemyPos);
        GameLogger.debug("[INTEL] " + agent.getId().getName() + " broadcasting enemy position: " + enemyPos);
    }
    
    /**
     * Generic message sending method
     */
    private void sendMessage(IComponentIdentifier target, TroopMessage message) {
        Map<String, Object> msg = new HashMap<>();
        msg.put(SFipa.PERFORMATIVE, SFipa.INFORM);
        msg.put(SFipa.CONTENT, message);
        msg.put(SFipa.RECEIVERS, new IComponentIdentifier[]{target});
        
        try {
            // Use reflection to access sendMessage method
            java.lang.reflect.Method method = agent.getClass().getMethod("sendMessage", Map.class);
            method.invoke(agent, msg);
        } catch (Exception e) {
            // Fallback: just log - messaging is supplementary to core BDI behavior
            GameLogger.debug("[MESSAGE] Could not send message to " + target.getName() + 
                           " (messaging may not be fully supported in this Jadex version)");
        }
    }
    
    // ========== MESSAGE HANDLERS ==========
    
    /**
     * Handle squad invitation from another troop
     */
    private void handleSquadInvite(SquadInviteMessage message) {
        IComponentIdentifier sender = message.getSender();
        
        // Don't join if already in a squad or too far away
        if (!squadMembers.isEmpty()) {
            GameLogger.debug("[SQUAD] " + agent.getId().getName() + " already in squad, declining invite");
            return;
        }
        
        int distance = position.getManhattanDistance(message.getPosition());
        if (distance > 10) {
            GameLogger.debug("[SQUAD] " + agent.getId().getName() + " too far from squad, declining");
            return;
        }
        
        // Accept invitation
        squadMembers.add(sender);
        squadMembers.add(agent.getId());
        
        if (message.isLeader()) {
            squadLeader = sender;
        } else {
            squadLeader = agent.getId(); // Become leader if inviter isn't
        }
        
        System.out.println("🤝 " + agent.getId().getName() + " joined squad with " + sender.getName());
        GameLogger.debug("[SQUAD] " + agent.getId().getName() + " accepted squad invite from " + sender.getName());
    }
    
    /**
     * Handle help request from another troop
     */
    private void handleHelpRequest(HelpRequestMessage message) {
        IComponentIdentifier sender = message.getSender();
        Location helpLocation = message.getPosition();
        
        // Only help if we're in good shape and close enough
        double ourHealth = (double) troopAmount / 10.0;
        int distance = position.getManhattanDistance(helpLocation);
        
        boolean canHelp = ourHealth > 0.5 && 
                         (morale == Enums.Morale.High || morale == Enums.Morale.Exalted) &&
                         distance <= 15;
        
        if (canHelp) {
            helpRequests.add(sender);
            System.out.println("🚑 " + agent.getId().getName() + " responding to help request from " + sender.getName());
            GameLogger.debug("[HELP] " + agent.getId().getName() + " will assist " + sender.getName() + 
                             " (distance: " + distance + ")");
            
            // Move toward ally in need
            BattleManager bm = BattleManager.getInstance();
            if (bm != null) {
                Location newPos = position.moveTowardGrid(helpLocation);
                if (!position.isSameGrid(newPos)) {
                    bm.moveTroop(agent.getId(), newPos);
                }
            }
        } else {
            GameLogger.debug("[HELP] " + agent.getId().getName() + " cannot help " + sender.getName() + 
                             " (health: " + String.format("%.0f%%", ourHealth * 100) + 
                             ", morale: " + morale + ", distance: " + distance + ")");
        }
    }
    
    /**
     * Handle rally point message
     */
    private void handleRallyPoint(RallyPointMessage message) {
        Location rallyPoint = message.getRallyPoint();
        String purpose = message.getPurpose();
        
        // Only follow if from our squad leader or if in our squad
        if (message.getSender().equals(squadLeader) || squadMembers.contains(message.getSender())) {
            System.out.println("📍 " + agent.getId().getName() + " moving to rally point: " + purpose);
            GameLogger.debug("[RALLY] " + agent.getId().getName() + " moving to rally point at " + 
                             rallyPoint + " for: " + purpose);
            
            // Move toward rally point
            BattleManager bm = BattleManager.getInstance();
            if (bm != null) {
                Location newPos = position.moveTowardGrid(rallyPoint);
                if (!position.isSameGrid(newPos)) {
                    bm.moveTroop(agent.getId(), newPos);
                }
            }
        }
    }
    
    /**
     * Handle enemy spotted message
     */
    private void handleEnemySpotted(EnemySpottedMessage message) {
        IComponentIdentifier enemyId = message.getEnemyId();
        Location enemyPos = message.getEnemyPosition();
        
        // Store enemy intelligence
        reportedEnemyPositions.put(enemyId, enemyPos);
        
        GameLogger.debug("[INTEL] " + agent.getId().getName() + " received intelligence: enemy at " + enemyPos);
        
        // High morale troops might take initiative
        if (morale == Enums.Morale.High || morale == Enums.Morale.Exalted) {
            int distance = position.getManhattanDistance(enemyPos);
            if (distance <= 10 && currentOrder.equals("Attack")) {
                GameLogger.debug("[INTEL] " + agent.getId().getName() + 
                                 " taking initiative to engage reported enemy");
            }
        }
    }
}
