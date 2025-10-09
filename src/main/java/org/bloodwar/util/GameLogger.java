package org.bloodwar.util;

/**
 * Colorful game logger with Portuguese (PT-BR) output
 * Supports debug mode toggle for detailed technical information
 */
public class GameLogger {
    // ANSI Color codes
    public static final String RESET = "\033[0m";
    public static final String BLACK = "\033[0;30m";
    public static final String RED = "\033[0;31m";
    public static final String GREEN = "\033[0;32m";
    public static final String YELLOW = "\033[0;33m";
    public static final String BLUE = "\033[0;34m";
    public static final String PURPLE = "\033[0;35m";
    public static final String CYAN = "\033[0;36m";
    public static final String WHITE = "\033[0;37m";
    
    // Bright colors
    public static final String BRIGHT_RED = "\033[1;31m";
    public static final String BRIGHT_GREEN = "\033[1;32m";
    public static final String BRIGHT_YELLOW = "\033[1;33m";
    public static final String BRIGHT_BLUE = "\033[1;34m";
    public static final String BRIGHT_PURPLE = "\033[1;35m";
    public static final String BRIGHT_CYAN = "\033[1;36m";
    public static final String BRIGHT_WHITE = "\033[1;37m";
    
    // Background colors
    public static final String BG_RED = "\033[41m";
    public static final String BG_GREEN = "\033[42m";
    public static final String BG_YELLOW = "\033[43m";
    public static final String BG_BLUE = "\033[44m";
    
    // Styles
    public static final String BOLD = "\033[1m";
    public static final String UNDERLINE = "\033[4m";
    
    // Debug mode flag (can be set via system property or environment variable)
    private static boolean showDebug = Boolean.parseBoolean(
        System.getProperty("bloodwar.showDebug", 
        System.getenv().getOrDefault("BLOODWAR_SHOW_DEBUG", "false"))
    );
    
    /**
     * Enable or disable debug mode
     */
    public static void setShowDebug(boolean enabled) {
        showDebug = enabled;
        if (enabled) {
            System.out.println(CYAN + "[DEBUG] Modo de depuração ativado" + RESET);
        }
    }
    
    /**
     * Check if debug mode is enabled
     */
    public static boolean isDebugEnabled() {
        return showDebug;
    }
    
    /**
     * Print debug message (only if showDebug is true)
     */
    public static void debug(String message) {
        if (showDebug) {
            System.out.println(CYAN + "[DEBUG] " + message + RESET);
        }
    }
    
    // ==================== BATTLE EVENTS ====================
    
    /**
     * Print battle start message
     */
    public static void battleStart() {
        System.out.println("\n" + BOLD + BRIGHT_YELLOW + "╔════════════════════════════════════════╗" + RESET);
        System.out.println(BOLD + BRIGHT_YELLOW + "║     🗡️  BATALHA INICIADA! ⚔️          ║" + RESET);
        System.out.println(BOLD + BRIGHT_YELLOW + "╚════════════════════════════════════════╝" + RESET + "\n");
    }
    
    /**
     * Print turn start message
     */
    public static void turnStart(int turnNumber) {
        System.out.println("\n" + BRIGHT_CYAN + "┌─────────────────────────────────────┐" + RESET);
        System.out.println(BRIGHT_CYAN + "│  ⏱️  TURNO " + turnNumber + " COMEÇA" + RESET);
        System.out.println(BRIGHT_CYAN + "└─────────────────────────────────────┘" + RESET);
    }
    
    /**
     * Print battle end message
     */
    public static void battleEnd(int winningTeam, int totalTurns) {
        System.out.println("\n" + BOLD + BRIGHT_RED + "╔════════════════════════════════════════╗" + RESET);
        System.out.println(BOLD + BRIGHT_RED + "║     🏆 BATALHA ENCERRADA! 🏆          ║" + RESET);
        System.out.println(BOLD + BRIGHT_RED + "╚════════════════════════════════════════╝" + RESET);
        
        if (winningTeam == 0) {
            System.out.println(BRIGHT_GREEN + "🎉 TIME 0 VENCEU! 🎉" + RESET);
        } else if (winningTeam == 1) {
            System.out.println(BRIGHT_GREEN + "🎉 TIME 1 VENCEU! 🎉" + RESET);
        } else {
            System.out.println(YELLOW + "⚖️  EMPATE - Todas as forças eliminadas!" + RESET);
        }
        System.out.println(WHITE + "Batalha durou " + BRIGHT_WHITE + totalTurns + WHITE + " turnos." + RESET + "\n");
    }
    
    // ==================== TROOP MOVEMENTS ====================
    
    /**
     * Print troop movement message
     */
    public static void troopMovement(String troopName, int team, String fromPos, String toPos) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        System.out.println(teamColor + "➜ " + troopName + RESET + 
                         " moveu-se: " + YELLOW + fromPos + RESET + 
                         " → " + GREEN + toPos + RESET);
    }
    
    /**
     * Print troop registration
     */
    public static void troopRegistered(String troopName, int team, String position, int count, String morale) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        System.out.println(teamColor + "⚔️  " + troopName + RESET + 
                         " (Time " + team + ") " +
                         "registrado em " + YELLOW + position + RESET +
                         " com " + BRIGHT_WHITE + count + RESET + " soldados" +
                         " | Moral: " + getMoraleColor(morale) + morale + RESET);
    }
    
    /**
     * Print troop order received
     */
    public static void orderReceived(String troopName, int team, String order) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        String orderColor = getOrderColor(order);
        System.out.println(teamColor + "📋 " + troopName + RESET + 
                         " recebeu ordem: " + orderColor + order + RESET);
    }
    
    /**
     * Print commander issuing orders
     */
    public static void commanderOrder(int team, String order, int troopCount) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        String orderColor = getOrderColor(order);
        System.out.println(teamColor + "👑 Comandante Time " + team + RESET + 
                         " ordenou " + orderColor + order + RESET + 
                         " para " + BRIGHT_WHITE + troopCount + RESET + " tropas");
    }
    
    // ==================== COMBAT EVENTS ====================
    
    /**
     * Print combat start
     */
    public static void combatStart(String attacker, String defender) {
        System.out.println("\n" + BRIGHT_PURPLE + "⚔️  COMBATE: " + RESET + 
                         BRIGHT_RED + attacker + RESET + 
                         " vs " + 
                         BRIGHT_BLUE + defender + RESET);
    }
    
    /**
     * Print combat strength
     */
    public static void combatStrength(String troopName, int strength, String morale, boolean isAttacker) {
        String role = isAttacker ? "Atacante" : "Defensor";
        System.out.println("  " + role + ": " + BRIGHT_WHITE + strength + RESET + 
                         " (Moral: " + getMoraleColor(morale) + morale + RESET + ")");
    }
    
    /**
     * Print combat result - attacker wins
     */
    public static void combatWinAttacker(String attacker, String defender, int casualties, String newMorale) {
        System.out.println(BRIGHT_GREEN + "  ✓ " + attacker + " VENCEU!" + RESET);
        System.out.println(BRIGHT_RED + "  ✗ " + defender + " perdeu " + casualties + " tropas" + RESET);
        System.out.println("  Moral do defensor caiu para: " + getMoraleColor(newMorale) + newMorale + RESET);
    }
    
    /**
     * Print combat result - defender wins
     */
    public static void combatWinDefender(String attacker, String defender, int casualties, String newMorale) {
        System.out.println(BRIGHT_GREEN + "  ✓ " + defender + " RESISTIU!" + RESET);
        System.out.println(BRIGHT_RED + "  ✗ " + attacker + " perdeu " + casualties + " tropas" + RESET);
        System.out.println("  Moral do atacante caiu para: " + getMoraleColor(newMorale) + newMorale + RESET);
    }
    
    /**
     * Print troop elimination
     */
    public static void troopEliminated(String troopName, int team) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        System.out.println(BOLD + BRIGHT_RED + "💀 " + teamColor + troopName + RESET + 
                         BOLD + BRIGHT_RED + " FOI ELIMINADO!" + RESET);
    }
    
    // ==================== MORALE EVENTS ====================
    
    /**
     * Print morale change
     */
    public static void moraleChanged(String troopName, String oldMorale, String newMorale) {
        System.out.println("  💭 Moral de " + troopName + ": " + 
                         getMoraleColor(oldMorale) + oldMorale + RESET + 
                         " → " + 
                         getMoraleColor(newMorale) + newMorale + RESET);
    }
    
    /**
     * Print morale-based action
     */
    public static void moraleAction(String troopName, String action) {
        System.out.println(YELLOW + "⚠️  " + troopName + " - " + action + RESET);
    }
    
    /**
     * Print desertion
     */
    public static void desertion(String troopName) {
        System.out.println(BRIGHT_RED + "🏃 " + troopName + " DESERTOU do campo de batalha!" + RESET);
    }
    
    /**
     * Print heroic action
     */
    public static void heroicAction(String troopName, String action) {
        System.out.println(BRIGHT_YELLOW + "⭐ AÇÃO HEROICA! " + troopName + " - " + action + RESET);
    }
    
    // ==================== STATUS ====================
    
    /**
     * Print battlefield status header
     */
    public static void statusHeader() {
        System.out.println("\n" + BRIGHT_WHITE + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" + RESET);
        System.out.println(BRIGHT_WHITE + "  📊 STATUS DO CAMPO DE BATALHA" + RESET);
        System.out.println(BRIGHT_WHITE + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" + RESET);
    }
    
    /**
     * Print team header
     */
    public static void teamHeader(int team) {
        String color = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        System.out.println(color + "▶ Time " + team + ":" + RESET);
    }
    
    /**
     * Print troop status
     */
    public static void troopStatus(String troopName, int count, String position, String morale) {
        System.out.println("  • " + BRIGHT_WHITE + troopName + RESET + 
                         ": " + GREEN + count + RESET + " tropas" +
                         " @ " + YELLOW + position + RESET +
                         " (Moral: " + getMoraleColor(morale) + morale + RESET + ")");
    }
    
    /**
     * Print final status
     */
    public static void finalStatus(String troopName, int team, boolean survived, int count) {
        String teamColor = team == 0 ? BRIGHT_BLUE : BRIGHT_RED;
        String status;
        if (survived) {
            status = BRIGHT_GREEN + "SOBREVIVEU com " + count + " tropas" + RESET;
        } else {
            status = BRIGHT_RED + "ELIMINADO" + RESET;
        }
        System.out.println(teamColor + "Time " + team + RESET + " - " + 
                         BRIGHT_WHITE + troopName + RESET + ": " + status);
    }
    
    // ==================== HELPER METHODS ====================
    
    /**
     * Get color for morale level
     */
    private static String getMoraleColor(String morale) {
        switch (morale.toLowerCase()) {
            case "exalted":
            case "exaltada":
                return BRIGHT_GREEN;
            case "high":
            case "alta":
                return GREEN;
            case "normal":
                return WHITE;
            case "low":
            case "baixa":
                return YELLOW;
            case "crippled":
            case "despedaçada":
                return BRIGHT_RED;
            default:
                return WHITE;
        }
    }
    
    /**
     * Get color for order type
     */
    private static String getOrderColor(String order) {
        switch (order.toLowerCase()) {
            case "attack":
            case "atacar":
                return BRIGHT_RED;
            case "advance":
            case "avançar":
                return BRIGHT_YELLOW;
            case "defend":
            case "defender":
                return BRIGHT_BLUE;
            case "retreat":
            case "recuar":
                return YELLOW;
            default:
                return WHITE;
        }
    }
}
