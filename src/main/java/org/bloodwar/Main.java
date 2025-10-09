package org.bloodwar;

import jadex.base.PlatformConfigurationHandler;
import jadex.base.Starter;
import jadex.bridge.IExternalAccess;
import jadex.bridge.service.types.cms.CreationInfo;
import org.bloodwar.scenery.Map;
import org.bloodwar.battle.BattleManager;
import org.bloodwar.util.GameLogger;

/**
 *  Main for starting the BloodWar application programmatically.
 *
 *  To start the application via this Main.java Jadex platform
 *  as well as the BloodWar components must be in classpath.
 */
public class Main
{
    /**
     *  Start a platform and the BloodWar application.
     */
    public static void main(String[] args)
    {
        System.out.println(GameLogger.BOLD + GameLogger.BRIGHT_YELLOW + "=== BLOODWAR: Simulação de Batalha em Turnos ===" + GameLogger.RESET + "\n");
        
        // Check if debug mode should be enabled
        for (String arg : args) {
            if (arg.equalsIgnoreCase("--debug") || arg.equalsIgnoreCase("-d")) {
                GameLogger.setShowDebug(true);
            }
        }
        
        System.out.println(GameLogger.WHITE + "💡 Dica: Use " + GameLogger.BRIGHT_CYAN + "--debug" + GameLogger.WHITE + 
                         " ou " + GameLogger.BRIGHT_CYAN + "-d" + GameLogger.WHITE + 
                         " para ativar mensagens de depuração" + GameLogger.RESET);
        System.out.println(GameLogger.WHITE + "   Exemplo: " + GameLogger.BRIGHT_CYAN + "./gradlew run --args=\"--debug\"" + GameLogger.RESET + "\n");
        
        // Initialize the map for the battle
        Map battleMap = new Map(100, 100, "Plains");
        System.out.println(GameLogger.GREEN + "✓ Mapa BloodWar inicializado: " + GameLogger.BRIGHT_WHITE + 
                         battleMap.getWidth() + "x" + battleMap.getHeight() + GameLogger.RESET);

        // Initialize the battle manager
        BattleManager.getInstance(battleMap);
        System.out.println(GameLogger.GREEN + "✓ Gerenciador de Batalha inicializado com sistema de combate em turnos" + GameLogger.RESET);
        System.out.println(GameLogger.GREEN + "✓ Sistema de Moral: ATIVO - afeta eficácia em combate" + GameLogger.RESET);

        // Start the Jadex platform
        System.out.println("\n" + GameLogger.BRIGHT_BLUE + "⚙️  Iniciando plataforma Jadex..." + GameLogger.RESET);
        IExternalAccess platform = Starter.createPlatform(PlatformConfigurationHandler.getDefaultNoGui()).get();

        // Create and start the BloodWar application
        CreationInfo ci = new CreationInfo().setFilename("org/bloodwar/Bloodwar.application.xml");
        platform.createComponent(ci).get();

        System.out.println(GameLogger.BRIGHT_GREEN + "✅ Aplicação BloodWar iniciada com sucesso!" + GameLogger.RESET);
        System.out.println("\n" + GameLogger.YELLOW + "⏳ Batalha iniciará automaticamente quando todos os agentes estiverem prontos..." + GameLogger.RESET);
        System.out.println(GameLogger.YELLOW + "👀 Observe o console para acompanhar o progresso da batalha em turnos!" + GameLogger.RESET + "\n");
    }
}