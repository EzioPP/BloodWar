package org.bloodwar.battle;

import org.bloodwar.military.types.Enums;
import org.bloodwar.military.types.TroopType;
import org.bloodwar.scenery.Location;
import org.bloodwar.scenery.Map;
import org.bloodwar.scenery.TerrainMap;
import org.bloodwar.scenery.TerrainType;
import org.bloodwar.scenery.TerrainTile;
import org.bloodwar.military.agents.troop.TroopAgent;
import org.bloodwar.util.GameLogger;
import jadex.bridge.IComponentIdentifier;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages turn-based battle coordination, combat resolution, and troop tracking
 */
public class BattleManager {
    private static BattleManager instance;
    
    private final Map battleMap;
    private final TerrainMap terrainMap; // NEW: Terrain system
    private final java.util.Map<IComponentIdentifier, TroopInfo> troops;
    private final java.util.Map<IComponentIdentifier, CommanderInfo> commanders;
    private final java.util.Map<Integer, Set<IComponentIdentifier>> teams;
    private final java.util.Map<IComponentIdentifier, String> troopOrders;
    
    // Store direct references to agent instances for notification
    private final java.util.Map<IComponentIdentifier, Object> agentInstances;
    
    // Event log for displaying important events during the turn
    private final List<String> turnEvents;
    
    private int currentTurn = 0;
    private boolean battleActive = false;
    private final Random random = new Random();
    
    // Combat constants
    private static final int BASE_ATTACK = 10;
    private static final int BASE_DEFENSE = 5;
    private static final double MORALE_MULTIPLIER = 0.3; // 30% impact from morale
    private static final int COMBAT_RANGE = 5; // Grid cells within this range can fight (reduced for closer engagement)
    
    private BattleManager(Map battleMap) {
        this.battleMap = battleMap;
        this.terrainMap = new TerrainMap(50, 50); // Generate 50x50 terrain
        this.troops = new ConcurrentHashMap<>();
        this.commanders = new ConcurrentHashMap<>();
        this.teams = new HashMap<>();
        this.troopOrders = new ConcurrentHashMap<>();
        this.agentInstances = new ConcurrentHashMap<>();
        this.turnEvents = new ArrayList<>();
        teams.put(0, new HashSet<>());
        teams.put(1, new HashSet<>());
        
        // Print terrain map on initialization
        System.out.println("\n" + terrainMap.visualize());
    }
    
    public static synchronized BattleManager getInstance(Map battleMap) {
        if (instance == null) {
            instance = new BattleManager(battleMap);
        }
        return instance;
    }
    
    public static BattleManager getInstance() {
        return instance;
    }
    
    // Troop and Commander registration
    public void registerTroop(IComponentIdentifier troopId, int team, Location startPos, int troopCount, Enums.Morale morale, Object agentInstance) {
        registerTroop(troopId, team, startPos, troopCount, morale, agentInstance, TroopType.INFANTRY);
    }
    
    public void registerTroop(IComponentIdentifier troopId, int team, Location startPos, int troopCount, Enums.Morale morale, Object agentInstance, TroopType troopType) {
        TroopInfo info = new TroopInfo(troopId, team, startPos, troopCount, morale, troopType);
        troops.put(troopId, info);
        teams.get(team).add(troopId);
        battleMap.placeEntity(startPos, troopId);
        agentInstances.put(troopId, agentInstance);
        GameLogger.troopRegistered(troopId.getName(), team, startPos.toString(), troopCount, morale.toString());
        GameLogger.debug("Registered " + troopType + " troop: " + troopId.getName() + " (Team " + team + ") at " + startPos + " with " + troopCount + " soldiers, morale: " + morale);
    }
    
    // Backward compatibility method for existing code
    public void registerTroop(IComponentIdentifier troopId, int team, Location startPos, int troopCount, Enums.Morale morale) {
        registerTroop(troopId, team, startPos, troopCount, morale, null, TroopType.INFANTRY);
    }
    
    public void registerCommander(IComponentIdentifier commanderId, int team, Location startPos) {
        CommanderInfo info = new CommanderInfo(commanderId, team, startPos);
        commanders.put(commanderId, info);
        teams.get(team).add(commanderId);
        GameLogger.debug("Registered commander: " + commanderId.getName() + " (Team " + team + ") at " + startPos);
    }
    
    private Thread battleThread;
    
    // Battle management
    public synchronized void startBattle() {
        GameLogger.debug("startBattle() called! Current battleActive: " + battleActive);
        if (battleActive || battleThread != null) {
            GameLogger.debug("Battle already active or thread exists, ignoring start request");
            return; // Prevent multiple starts
        }
        
        GameLogger.debug("Starting battle now!");
        battleActive = true;
        currentTurn = 1;
        GameLogger.battleStart();
        GameLogger.turnStart(currentTurn);
        printBattlefieldStatus();
        
        // Start battle processing in separate thread
        battleThread = new Thread(this::runBattleLoop);
        battleThread.start();
        GameLogger.debug("Battle thread started!");
    }
    
    private void runBattleLoop() {
        while (battleActive) {
            try {
                Thread.sleep(2000); // Wait 2 seconds between turns
                if (battleActive) {
                    processTurn();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
    public void processTurn() {
        if (!battleActive) return;
        
        GameLogger.debug("Processing Turn " + currentTurn);
        
        // Clear events from previous turn
        turnEvents.clear();
        
        // Reset per-turn state (abilities, etc.)
        for (TroopInfo troop : troops.values()) {
            troop.resetTurnState();
        }
        
        // 1. Process movement orders
        processMovements();
        
        // 2. Resolve combat between nearby enemies
        resolveCombat();
        
        // 3. Check for battle end conditions
        if (checkBattleEnd()) {
            endBattle();
            return;
        }
        
        // 4. Advance to next turn
        currentTurn++;
        clearScreen();  // Clear screen before displaying new turn
        GameLogger.turnStart(currentTurn);
        printBattlefieldStatus();
    }
    
    /**
     * Add an event to be displayed in the turn summary
     */
    public void logEvent(String event) {
        if (turnEvents.size() < 10) { // Limit to 10 most recent events
            turnEvents.add(event);
        }
    }
    
    /**
     * Clear the console screen for a cleaner display
     * Uses multiple newlines for compatibility across terminals
     */
    private void clearScreen() {
        // Try ANSI escape code first (works in most modern terminals)
        System.out.print("\033[H\033[2J");
        System.out.flush();
        
        // Also print newlines as fallback for terminals that don't support ANSI
        // This creates visual separation even if screen doesn't actually clear
        for (int i = 0; i < 50; i++) {
            System.out.println();
        }
    }
    
    private void processMovements() {
        GameLogger.debug("Processing movements for " + troops.size() + " troops");
        
        int movementCount = 0;
        for (TroopInfo troop : troops.values()) {
            String troopName = troop.getTroopId().getName();
            
            if (!troop.isAlive()) {
                GameLogger.debug(troopName + " is not alive, skipping movement");
                continue;
            }
            
            if (!troop.hasPendingMovement()) {
                GameLogger.debug(troopName + " has no pending movement");
                continue;
            }
            
            Location oldPos = troop.getPosition();
            Location newPos = troop.processPendingMovement();
            
            battleMap.removeEntity(oldPos);
            battleMap.placeEntity(newPos, troop.getTroopId());
            
            GameLogger.troopMovement(troopName, troop.getTeam(), oldPos.toString(), newPos.toString());
            GameLogger.debug(troopName + " moved from " + oldPos + " to " + newPos);
            movementCount++;
        }
        
        GameLogger.debug("Processed " + movementCount + " movements this turn");
    }
    
    private void resolveCombat() {
        Set<IComponentIdentifier> alreadyFought = new HashSet<>();
        
        for (TroopInfo attacker : troops.values()) {
            if (!attacker.isAlive() || alreadyFought.contains(attacker.getTroopId())) continue;
            
            // Find nearest enemy within combat range
            TroopInfo target = findNearestEnemy(attacker);
            if (target != null && !alreadyFought.contains(target.getTroopId())) {
                resolveCombatBetween(attacker, target);
                alreadyFought.add(attacker.getTroopId());
                alreadyFought.add(target.getTroopId());
            }
        }
    }
    
    private TroopInfo findNearestEnemy(TroopInfo troop) {
        TroopInfo nearest = null;
        int minDistance = COMBAT_RANGE;
        
        for (TroopInfo other : troops.values()) {
            if (!other.isAlive() || other.getTeam() == troop.getTeam()) continue;
            
            int gridDistance = troop.getPosition().getManhattanDistance(other.getPosition());
            if (gridDistance <= COMBAT_RANGE && gridDistance < minDistance) {
                minDistance = gridDistance;
                nearest = other;
            }
        }
        
        return nearest;
    }
    
    private void resolveCombatBetween(TroopInfo attacker, TroopInfo defender) {
        final String BRIGHT_RED = "\u001B[91m";
        final String BRIGHT_GREEN = "\u001B[92m";
        final String BRIGHT_YELLOW = "\u001B[93m";
        final String BRIGHT_CYAN = "\u001B[96m";
        final String BRIGHT_MAGENTA = "\u001B[95m";
        final String RESET = "\u001B[0m";
        
        GameLogger.combatStart(attacker.getTroopId().getName(), defender.getTroopId().getName());
        
        // Build troop position map for flanking calculations
        java.util.Map<Location, TroopInfo> troopPositions = new HashMap<>();
        for (TroopInfo t : troops.values()) {
            if (t.isAlive()) {
                troopPositions.put(t.getPosition(), t);
            }
        }
        
        // Calculate attack strength with all modifiers
        int attackerStrength = calculateCombatStrength(attacker, true);
        int defenderStrength = calculateCombatStrength(defender, false);
        
        // Calculate flanking bonus
        int flankingBonus = CombatModifiers.calculateFlankingBonus(attacker, defender, troopPositions);
        if (flankingBonus > 0) {
            attackerStrength += flankingBonus;
            String flankEvent = "🎯 " + BRIGHT_CYAN + attacker.getTroopId().getName() + " flanks " + 
                              defender.getTroopId().getName() + " (+" + flankingBonus + " attack)" + RESET;
            logEvent(flankEvent);
            GameLogger.debug("[FLANKING] " + attacker.getTroopId().getName() + " gained +" + flankingBonus + " flanking bonus");
        }
        
        // Terrain matchup bonuses
        TerrainType attackerTerrain = terrainMap.getTerrainAt(attacker.getPosition());
        int terrainMatchup = CombatModifiers.getTerrainMatchupBonus(attacker.getTroopType(), attackerTerrain);
        if (terrainMatchup != 0) {
            attackerStrength += terrainMatchup;
            GameLogger.debug("[TERRAIN MATCHUP] " + attacker.getTroopType() + " on " + attackerTerrain + 
                           ": " + (terrainMatchup > 0 ? "+" : "") + terrainMatchup);
        }
        
        GameLogger.combatStrength(attacker.getTroopId().getName(), attackerStrength, attacker.getMorale().toString(), true);
        GameLogger.combatStrength(defender.getTroopId().getName(), defenderStrength, defender.getMorale().toString(), false);
        
        // Resolve combat with randomness
        int attackRoll = attackerStrength + random.nextInt(10);
        int defenseRoll = defenderStrength + random.nextInt(10);
        
        // Check for critical hit or glancing blow
        boolean isCritical = CombatModifiers.isCriticalHit(attacker.getTroopType(), attacker.getMorale());
        boolean isGlancing = !isCritical && CombatModifiers.isGlancingBlow(attacker.getMorale());
        
        if (attackRoll > defenseRoll) {
            // Attacker wins
            int baseCasualties = Math.min(defender.getTroopCount(), random.nextInt(3) + 1);
            int actualCasualties = CombatModifiers.applyDamageMultiplier(baseCasualties, isCritical, isGlancing);
            actualCasualties = Math.min(defender.getTroopCount(), actualCasualties);
            
            // Check for special combat events before applying damage
            CombatModifiers.CombatEvent defenderEvent = CombatModifiers.checkForSpecialEvent(defender, actualCasualties);
            
            // Apply special event effects
            if (defenderEvent == CombatModifiers.CombatEvent.HEROIC_DEFENSE) {
                actualCasualties = Math.max(1, actualCasualties / 2);
                String heroicEvent = "🛡️ " + BRIGHT_MAGENTA + defender.getTroopId().getName() + 
                                   " mounts a HEROIC DEFENSE! (casualties halved)" + RESET;
                logEvent(heroicEvent);
            } else if (defenderEvent == CombatModifiers.CombatEvent.LAST_STAND) {
                // Counter-attack despite losing
                int counterCasualties = Math.min(attacker.getTroopCount(), 2);
                attacker.takeCasualties(counterCasualties);
                String lastStandEvent = "⚔️ " + BRIGHT_YELLOW + defender.getTroopId().getName() + 
                                       " fights a LAST STAND! (inflicted " + counterCasualties + " casualties)" + RESET;
                logEvent(lastStandEvent);
                notifyAgentOfCasualties(attacker.getTroopId(), counterCasualties);
            }
            
            defender.takeCasualties(actualCasualties);
            attacker.boostMorale();
            defender.decreaseMorale();
            
            // Combat result message with special indicators
            String combatStyle = isCritical ? "💥 CRITICAL HIT! " : (isGlancing ? "~ Glancing blow " : "");
            String event = combatStyle + "⚔️  " + BRIGHT_GREEN + attacker.getTroopId().getName() + RESET + 
                          " (" + attacker.getTroopType().getIcon() + ") defeated " + 
                          BRIGHT_RED + defender.getTroopId().getName() + RESET + 
                          " (" + defender.getTroopType().getIcon() + ") (-" + actualCasualties + " casualties)";
            logEvent(event);
            
            // Notify agents
            notifyAgentOfCasualties(defender.getTroopId(), actualCasualties);
            notifyAgentOfMoraleChange(attacker.getTroopId(), attacker.getMorale());
            notifyAgentOfMoraleChange(defender.getTroopId(), defender.getMorale());
            
            GameLogger.combatWinAttacker(attacker.getTroopId().getName(), defender.getTroopId().getName(), 
                                        actualCasualties, defender.getMorale().toString());
            
            // Check for rout after taking casualties
            if (defenderEvent == CombatModifiers.CombatEvent.ROUT) {
                int extraCasualties = Math.min(defender.getTroopCount(), defender.getTroopCount() / 4);
                defender.takeCasualties(extraCasualties);
                String routEvent = "💨 " + BRIGHT_RED + defender.getTroopId().getName() + 
                                  " ROUTS! (+" + extraCasualties + " casualties from fleeing)" + RESET;
                logEvent(routEvent);
                notifyAgentOfCasualties(defender.getTroopId(), extraCasualties);
            }
            
            if (!defender.isAlive()) {
                battleMap.removeEntity(defender.getPosition());
                GameLogger.troopEliminated(defender.getTroopId().getName(), defender.getTeam());
                String elimEvent = "💀 " + BRIGHT_RED + defender.getTroopId().getName() + " eliminated!" + RESET;
                logEvent(elimEvent);
            }
        } else {
            // Defender wins or draws
            int baseCasualties = Math.min(attacker.getTroopCount(), random.nextInt(2) + 1);
            boolean defenderCritical = CombatModifiers.isCriticalHit(defender.getTroopType(), defender.getMorale());
            int actualCasualties = CombatModifiers.applyDamageMultiplier(baseCasualties, defenderCritical, false);
            actualCasualties = Math.min(attacker.getTroopCount(), actualCasualties);
            
            attacker.takeCasualties(actualCasualties);
            defender.boostMorale();
            attacker.decreaseMorale();
            
            // Combat result message
            String combatStyle = defenderCritical ? "💥 CRITICAL COUNTER! " : "";
            String event = combatStyle + "🛡️  " + BRIGHT_YELLOW + defender.getTroopId().getName() + RESET + 
                          " (" + defender.getTroopType().getIcon() + ") defended against " + 
                          attacker.getTroopId().getName() + " (" + attacker.getTroopType().getIcon() + ")" +
                          " (-" + actualCasualties + " attacker casualties)";
            logEvent(event);
            
            // Notify agents
            notifyAgentOfCasualties(attacker.getTroopId(), actualCasualties);
            notifyAgentOfMoraleChange(defender.getTroopId(), defender.getMorale());
            notifyAgentOfMoraleChange(attacker.getTroopId(), attacker.getMorale());
            
            GameLogger.combatWinDefender(attacker.getTroopId().getName(), defender.getTroopId().getName(), 
                                        actualCasualties, attacker.getMorale().toString());
            
            // Check for rally
            CombatModifiers.CombatEvent defenderEvent = CombatModifiers.checkForSpecialEvent(defender, 0);
            if (defenderEvent == CombatModifiers.CombatEvent.RALLY) {
                // Boost nearby allies' morale
                for (TroopInfo ally : troops.values()) {
                    if (ally.getTeam() == defender.getTeam() && ally.isAlive() && 
                        ally.getTroopId() != defender.getTroopId()) {
                        int distance = ally.getPosition().getManhattanDistance(defender.getPosition());
                        if (distance <= 5) {
                            ally.boostMorale();
                            notifyAgentOfMoraleChange(ally.getTroopId(), ally.getMorale());
                        }
                    }
                }
                String rallyEvent = "📣 " + BRIGHT_CYAN + defender.getTroopId().getName() + 
                                   " RALLIES nearby allies! (morale boost)" + RESET;
                logEvent(rallyEvent);
            }
            
            if (!attacker.isAlive()) {
                battleMap.removeEntity(attacker.getPosition());
                GameLogger.troopEliminated(attacker.getTroopId().getName(), attacker.getTeam());
                String elimEvent = "💀 " + BRIGHT_RED + attacker.getTroopId().getName() + " eliminated!" + RESET;
                logEvent(elimEvent);
            }
        }
    }
    
    private int calculateCombatStrength(TroopInfo troop, boolean isAttacking) {
        int baseStrength = isAttacking ? BASE_ATTACK : BASE_DEFENSE;
        double moraleModifier = getMoraleModifier(troop.getMorale());
        
        // Get terrain bonuses/penalties
        TerrainType terrain = terrainMap.getTerrainAt(troop.getPosition());
        int terrainBonus = isAttacking ? terrain.getAttackBonus() : terrain.getDefenseBonus();
        
        // Get troop type bonuses
        TroopType troopType = troop.getTroopType();
        int troopTypeBonus = isAttacking ? troopType.getAttackBonus() : troopType.getDefenseBonus();
        
        int strength = (int) ((baseStrength + troop.getTroopCount() + terrainBonus + troopTypeBonus) * 
                              (1.0 + moraleModifier * MORALE_MULTIPLIER));
        
        // Log terrain effects
        if (terrainBonus != 0) {
            GameLogger.debug("[TERRAIN COMBAT] " + troop.getTroopId().getName() + " on " + terrain + 
                             ": " + (isAttacking ? "attack" : "defense") + " bonus = " + terrainBonus);
        }
        
        // Log troop type effects
        if (troopTypeBonus != 0) {
            GameLogger.debug("[TROOP TYPE] " + troop.getTroopId().getName() + " (" + troopType + ")" +
                             ": " + (isAttacking ? "attack" : "defense") + " bonus = " + troopTypeBonus);
        }
        
        return strength;
    }
    
    private double getMoraleModifier(Enums.Morale morale) {
        switch (morale) {
            case Exalted: return 1.0;
            case High: return 0.5;
            case Normal: return 0.0;
            case Low: return -0.5;
            case Crippled: return -1.0;
            default: return 0.0;
        }
    }
    
    private boolean checkBattleEnd() {
        int team0Alive = 0, team1Alive = 0;
        
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive()) {
                if (troop.getTeam() == 0) team0Alive++;
                else team1Alive++;
            }
        }
        
        return team0Alive == 0 || team1Alive == 0;
    }
    
    private void endBattle() {
        battleActive = false;
        
        int team0Alive = 0, team1Alive = 0;
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive()) {
                if (troop.getTeam() == 0) team0Alive++;
                else team1Alive++;
            }
        }
        
        int winner = -1;
        if (team0Alive > 0) winner = 0;
        else if (team1Alive > 0) winner = 1;
        
        GameLogger.battleEnd(winner, currentTurn);
        printFinalStatus();
    }
    
    private void printBattlefieldStatus() {
        final String RESET = "\u001B[0m";
        final String BRIGHT_WHITE = "\u001B[97m";
        final String BRIGHT_BLUE = "\u001B[94m";
        final String BRIGHT_RED = "\u001B[91m";
        final String BRIGHT_YELLOW = "\u001B[93m";
        final String BRIGHT_CYAN = "\u001B[96m";
        
        // Print compact battle summary at the top
        System.out.println(BRIGHT_WHITE + "╔═══════════════════════════════════════════════════════╗" + RESET);
        System.out.println(BRIGHT_WHITE + "║           " + BRIGHT_YELLOW + "⚔️  BLOODWAR BATTLEFIELD ⚔️" + BRIGHT_WHITE + "            ║" + RESET);
        System.out.println(BRIGHT_WHITE + "╚═══════════════════════════════════════════════════════╝" + RESET);
        
        // Calculate team statistics
        int team0Count = 0, team1Count = 0;
        int team0Troops = 0, team1Troops = 0;
        double team0AvgMorale = 0, team1AvgMorale = 0;
        
        for (IComponentIdentifier id : teams.get(0)) {
            TroopInfo troop = troops.get(id);
            if (troop != null && troop.isAlive()) {
                team0Troops++;
                team0Count += troop.getTroopCount();
                team0AvgMorale += getMoraleValue(troop.getMorale());
            }
        }
        
        for (IComponentIdentifier id : teams.get(1)) {
            TroopInfo troop = troops.get(id);
            if (troop != null && troop.isAlive()) {
                team1Troops++;
                team1Count += troop.getTroopCount();
                team1AvgMorale += getMoraleValue(troop.getMorale());
            }
        }
        
        team0AvgMorale = team0Troops > 0 ? team0AvgMorale / team0Troops : 0;
        team1AvgMorale = team1Troops > 0 ? team1AvgMorale / team1Troops : 0;
        
        // Print team summary
        System.out.println(BRIGHT_CYAN + "  Turn: " + BRIGHT_WHITE + currentTurn + RESET + 
                         "  │  " + BRIGHT_BLUE + "Team 0: " + team0Troops + " units (" + team0Count + " soldiers)" + RESET +
                         "  │  " + BRIGHT_RED + "Team 1: " + team1Troops + " units (" + team1Count + " soldiers)" + RESET);
        System.out.println();
        
        // Print important events from this turn
        if (!turnEvents.isEmpty()) {
            System.out.println(BRIGHT_WHITE + "┌─ RECENT EVENTS ───────────────────────────────────────┐" + RESET);
            for (String event : turnEvents) {
                System.out.println("  " + event);
            }
            System.out.println(BRIGHT_WHITE + "└───────────────────────────────────────────────────────┘" + RESET);
            System.out.println();
        }
        
        // Print visual battlefield map
        printVisualBattlefield();
        
        // Print compact troop status (only alive troops)
        System.out.println(BRIGHT_WHITE + "┌─ TROOP STATUS ────────────────────────────────────────┐" + RESET);
        
        for (int team = 0; team <= 1; team++) {
            String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
            System.out.println(teamColor + "  ▶ Team " + team + ":" + RESET);
            
            int troopNum = 0;
            for (IComponentIdentifier id : teams.get(team)) {
                TroopInfo troop = troops.get(id);
                if (troop != null && troop.isAlive()) {
                    String moraleSymbol = getMoraleSymbol(troop.getMorale());
                    String moraleColor = getMoraleColor(troop.getMorale());
                    
                    System.out.println("    " + teamColor + troop.getTroopId().getName() + RESET + 
                                     " " + troop.getTroopType().getIcon() + " [" + troop.getTroopType() + "]: " + 
                                     BRIGHT_WHITE + troop.getTroopCount() + RESET + " soldiers " +
                                     "@ (" + (int)troop.getPosition().getX() + "," + (int)troop.getPosition().getY() + ") " +
                                     moraleColor + moraleSymbol + " " + troop.getMorale() + RESET);
                    troopNum++;
                }
            }
            if (troopNum == 0) {
                System.out.println("    " + BRIGHT_WHITE + "--- All troops eliminated ---" + RESET);
            }
        }
        
        System.out.println(BRIGHT_WHITE + "└───────────────────────────────────────────────────────┘" + RESET);
        System.out.println();
    }
    
    /**
     * Get numeric value for morale (for averaging)
     */
    private double getMoraleValue(Enums.Morale morale) {
        switch (morale) {
            case Exalted: return 5.0;
            case High: return 4.0;
            case Normal: return 3.0;
            case Low: return 2.0;
            case Crippled: return 1.0;
            default: return 3.0;
        }
    }
    
    /**
     * Get symbol for morale display
     */
    private String getMoraleSymbol(Enums.Morale morale) {
        switch (morale) {
            case Exalted: return "⚔";
            case High: return "●";
            case Normal: return "○";
            case Low: return "◌";
            case Crippled: return "×";
            default: return "○";
        }
    }
    
    /**
     * Get color for morale display
     */
    private String getMoraleColor(Enums.Morale morale) {
        final String BRIGHT_GREEN = "\u001B[92m";
        final String BRIGHT_YELLOW = "\u001B[93m";
        final String WHITE = "\u001B[97m";
        final String BRIGHT_MAGENTA = "\u001B[95m";
        final String BRIGHT_RED = "\u001B[91m";
        
        switch (morale) {
            case Exalted: return BRIGHT_GREEN;
            case High: return BRIGHT_YELLOW;
            case Normal: return WHITE;
            case Low: return BRIGHT_MAGENTA;
            case Crippled: return BRIGHT_RED;
            default: return WHITE;
        }
    }
    
    /**
     * Print a visual representation of the battlefield with terrain and troops
     */
    private void printVisualBattlefield() {
        final int DISPLAY_WIDTH = 50;
        final int DISPLAY_HEIGHT = 50; // Fixed: was 25, now matches actual battlefield size
        
        // Color codes
        final String RESET = "\u001B[0m";
        final String TEAM0_COLOR = "\u001B[94m"; // Bright Blue
        final String TEAM1_COLOR = "\u001B[91m"; // Bright Red
        final String TERRAIN_COLOR = "\u001B[90m"; // Dark Gray
        
        System.out.println("┌─ 🗺️  BATTLEFIELD MAP ──────────────────────────────┐");
        
        // Build troop position map
        java.util.Map<String, TroopInfo> troopPositions = new HashMap<>();
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive()) {
                Location pos = troop.getPosition();
                String key = (int)pos.getX() + "," + (int)pos.getY();
                troopPositions.put(key, troop);
            }
        }
        
        // Print map (only show 30x30 centered area with troops)
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        
        // Find bounds of troop positions
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive()) {
                int x = (int)troop.getPosition().getX();
                int y = (int)troop.getPosition().getY();
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        
        // Add padding
        minX = Math.max(0, minX - 5);
        maxX = Math.min(DISPLAY_WIDTH - 1, maxX + 5);
        minY = Math.max(0, minY - 5);
        maxY = Math.min(DISPLAY_HEIGHT - 1, maxY + 5);
        
        // Limit display size
        int displayWidth = Math.min(50, maxX - minX + 1);
        int displayHeight = Math.min(25, maxY - minY + 1);
        
        for (int y = minY; y < minY + displayHeight; y++) {
            System.out.print("│ ");
            for (int x = minX; x < minX + displayWidth; x++) {
                String key = x + "," + y;
                
                if (troopPositions.containsKey(key)) {
                    // Show troop
                    TroopInfo troop = troopPositions.get(key);
                    String color = troop.getTeam() == 0 ? TEAM0_COLOR : TEAM1_COLOR;
                    
                    // Choose symbol based on morale
                    char symbol;
                    switch (troop.getMorale()) {
                        case Exalted:
                            symbol = '⚔'; // Exalted - ready to fight!
                            break;
                        case High:
                            symbol = '●'; // High morale - solid
                            break;
                        case Normal:
                            symbol = '○'; // Normal - regular
                            break;
                        case Low:
                            symbol = '◌'; // Low - weakened
                            break;
                        case Crippled:
                            symbol = '×'; // Crippled - broken
                            break;
                        default:
                            symbol = '○';
                    }
                    
                    System.out.print(color + symbol + RESET);
                } else {
                    // Show terrain
                    TerrainType terrain = terrainMap.getTerrainAt(new Location(x, y));
                    System.out.print(TERRAIN_COLOR + terrain.getSymbol() + RESET);
                }
            }
            System.out.println(" │");
        }
        
        System.out.println("└───────────────────────────────────────────────────┘");
        System.out.println("  Terrain: . Plains  ^ Hill  ♣ Forest  ≈ River  ~ Swamp");
        System.out.println("  " + TEAM0_COLOR + "●" + RESET + " Team 0  │  " + TEAM1_COLOR + "●" + RESET + " Team 1  │  Morale: ⚔ Exalted ● High ○ Normal ◌ Low × Crippled");
        System.out.println();
    }
    
    private void printFinalStatus() {
        System.out.println("\n" + GameLogger.BRIGHT_WHITE + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" + GameLogger.RESET);
        System.out.println(GameLogger.BRIGHT_WHITE + "  📋 RELATÓRIO FINAL" + GameLogger.RESET);
        System.out.println(GameLogger.BRIGHT_WHITE + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" + GameLogger.RESET);
        for (TroopInfo troop : troops.values()) {
            GameLogger.finalStatus(troop.getTroopId().getName(), troop.getTeam(), 
                                  troop.isAlive(), troop.getTroopCount());
        }
    }
    
    // Utility methods for agents
    public List<TroopInfo> getVisibleEnemies(int team) {
        List<TroopInfo> enemies = new ArrayList<>();
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive() && troop.getTeam() != team) {
                enemies.add(troop);
            }
        }
        return enemies;
    }
    
    public List<TroopInfo> getFriendlyTroops(int team) {
        List<TroopInfo> friendlies = new ArrayList<>();
        for (TroopInfo troop : troops.values()) {
            if (troop.isAlive() && troop.getTeam() == team) {
                friendlies.add(troop);
            }
        }
        return friendlies;
    }
    
    public void moveTroop(IComponentIdentifier troopId, Location newPosition) {
        TroopInfo troop = troops.get(troopId);
        String troopName = troopId.getName();
        
        if (troop == null) {
            GameLogger.debug(troopName + " not found in troop registry, cannot move");
            return;
        }
        
        if (!troop.isAlive()) {
            GameLogger.debug(troopName + " is not alive, cannot move");
            return;
        }
        
        GameLogger.debug(troopName + " movement request: " + troop.getPosition() + " -> " + newPosition);
        troop.setPendingMovement(newPosition);
        GameLogger.debug(troopName + " pending movement set successfully");
    }
    
    public boolean isBattleActive() {
        return battleActive;
    }
    
    public int getCurrentTurn() {
        return currentTurn;
    }
    
    public void setTroopOrder(IComponentIdentifier troopId, String order) {
        TroopInfo troop = troops.get(troopId);
        String troopName = troopId.getName();
        
        if (troop != null && troop.isAlive()) {
            GameLogger.debug("Setting " + troopName + " order to: " + order);
            troopOrders.put(troopId, order);
        } else {
            GameLogger.debug("Cannot set order for " + troopName + " - troop not found or not alive");
        }
    }
    
    public String getTroopOrder(IComponentIdentifier troopId) {
        return troopOrders.getOrDefault(troopId, "Idle");
    }
    
    /**
     * Public method for troops to initiate combat with specific target
     */
    public void simulateCombat(IComponentIdentifier attackerId, IComponentIdentifier defenderId) {
        TroopInfo attacker = troops.get(attackerId);
        TroopInfo defender = troops.get(defenderId);
        
        if (attacker == null || defender == null) {
            GameLogger.debug("Invalid combatants - attacker or defender not found");
            return;
        }
        
        if (!attacker.isAlive() || !defender.isAlive()) {
            GameLogger.debug("Cannot fight - one or both units are dead");
            return;
        }
        
        if (attacker.getTeam() == defender.getTeam()) {
            GameLogger.debug("Friendly fire prevented - same team");
            return;
        }
        
        int gridDistance = attacker.getPosition().getManhattanDistance(defender.getPosition());
        if (gridDistance > COMBAT_RANGE) {
            GameLogger.debug("Too far to attack - grid distance: " + gridDistance);
            return;
        }
        
        // Use the existing combat resolution system
        resolveCombatBetween(attacker, defender);
    }
    
    /**
     * Notify agent instance of casualties taken
     */
    private void notifyAgentOfCasualties(IComponentIdentifier agentId, int casualties) {
        Object agentInstance = agentInstances.get(agentId);
        if (agentInstance instanceof TroopAgent) {
            try {
                ((TroopAgent) agentInstance).takeCasualties(casualties);
            } catch (Exception e) {
                GameLogger.debug("Failed to notify " + agentId.getName() + " of casualties: " + e.getMessage());
            }
        } else {
            GameLogger.debug("No agent instance found for " + agentId.getName() + " to notify of casualties");
        }
    }
    
    /**
     * Notify agent instance of morale changes
     */
    private void notifyAgentOfMoraleChange(IComponentIdentifier agentId, Enums.Morale newMorale) {
        Object agentInstance = agentInstances.get(agentId);
        if (agentInstance instanceof TroopAgent) {
            try {
                ((TroopAgent) agentInstance).updateMoraleFromCombat(newMorale);
            } catch (Exception e) {
                GameLogger.debug("Failed to notify " + agentId.getName() + " of morale change: " + e.getMessage());
            }
        } else {
            GameLogger.debug("No agent instance found for " + agentId.getName() + " to notify of morale change");
        }
    }
    
    // ==================== TERRAIN QUERY METHODS ====================
    
    /**
     * Get terrain type at a specific location
     */
    public TerrainType getTerrainAt(Location location) {
        return terrainMap.getTerrainAt(location);
    }
    
    /**
     * Find all terrain of a specific type
     */
    public List<TerrainTile> findTerrainOfType(TerrainType type) {
        return terrainMap.findTerrainOfType(type);
    }
    
    /**
     * Find advantageous terrain near a location
     */
    public List<TerrainTile> findAdvantagousTerrainNear(Location center, int radius) {
        return terrainMap.findAdvantagousTerrainNear(center, radius);
    }
    
    /**
     * Find nearest terrain of a specific type
     */
    public TerrainTile findNearestTerrain(Location start, TerrainType type) {
        return terrainMap.findNearestTerrain(start, type);
    }
    
    /**
     * Get terrain in a radius around a location
     */
    public List<TerrainTile> getTerrainInRadius(Location center, int radius) {
        return terrainMap.getTerrainInRadius(center, radius);
    }
    
    /**
     * Get the terrain map for direct access
     */
    public TerrainMap getTerrainMap() {
        return terrainMap;
    }
}
