# Sistema de Batalha Multi-Agente com Jadex - BloodWar

## Visão Geral

Este projeto implementa um sistema de batalha multi-agente usando o framework Jadex BDI. O sistema simula combates táticos entre comandantes e suas tropas, utilizando arquitetura BDI (Belief-Desire-Intention) para decisões inteligentes e coordenação multi-agente.

## Arquitetura BDI Aplicada

### Princípios BDI Implementados

1. **Beliefs (Crenças)**: Conhecimento sobre o estado do mundo
   - Comandantes: posições de inimigos, força das tropas, moral
   - Tropas: ordens recebidas, saúde, moral, posição

2. **Desires/Goals (Desejos/Objetivos)**: O que os agentes querem alcançar
   - Múltiplos objetivos concorrentes com diferentes prioridades
   - Objetivos ativam baseado em mudanças nas crenças

3. **Intentions/Plans (Intenções/Planos)**: Como alcançar os objetivos
   - Planos executam quando seus objetivos são ativados
   - Planos específicos para cada situação tática

## Arquitetura do Sistema

### Componentes Principais

1. **CommanderAgent**: Agente comandante que gerencia táticas de batalha
   - **Beliefs**: enemyCount, totalFriendlyStrength, enemiesNearby, averageAllyHealth
   - **Goals**: UpdateSituationalAwarenessGoal, ManageBattleTactics, MaintainTroopMoraleGoal
   - **Plans**: Percepção contínua, decisões táticas, gerenciamento de moral

2. **TroopAgent**: Agente de tropa que executa ordens e toma decisões locais
   - **Beliefs**: troopAmount, morale, currentOrder, position, team
   - **Goals**: SurviveGoal, FollowOrdersGoal, SelfPreservationGoal, HeroicActionGoal, MaintainFormationGoal, RequestSupportGoal
   - **Plans**: Executar ordens, auto-preservação, ações heroicas, manter formação

3. **BattleManager**: Serviço singleton responsável pela lógica de combate global
   - Gerencia registro de agentes
   - Processa movimento e combate
   - Mantém estado do campo de batalha

### Características dos Agentes

#### Commander (Comandante)
- **Percepção Contínua**: Atualiza beliefs sobre o campo de batalha
- **Decisões Táticas**: Baseadas em força relativa, proximidade de inimigos, moral
- **Gerenciamento de Moral**: Ajusta táticas baseado na moral das tropas
- **Coordenação**: Emite ordens coordenadas (ataque, avanço, defesa, retirada)

#### Troop (Tropa)
- **Health**: 10 unidades (pode tomar baixas)
- **Moral**: Exalted → High → Normal → Low → Crippled
- **Obediência**: Varia com moral (95% em Exalted, 15% em Crippled)
- **Iniciativa**: Tropas com alta moral tomam ações heroicas
- **Auto-preservação**: Tropas com baixa moral hesitam ou desertam

### Níveis de Moral e Comportamento

#### Exalted (Exaltado)
- Obediência: 95%
- Comportamento: Liderança de carga, inspira aliados, iniciativa
- Modificador de força: +50%

#### High (Alto)
- Obediência: 85%
- Comportamento: Segue ordens com entusiasmo, ataques agressivos
- Modificador de força: +25%

#### Normal
- Obediência: 90%
- Comportamento: Desempenho padrão, segue ordens
- Modificador de força: 0%

#### Low (Baixo)
- Obediência: 45%
- Comportamento: Hesitação, execução atrasada, pede suporte
- Modificador de força: -25%

#### Crippled (Quebrado)
- Obediência: 15%
- Comportamento: Deserção, pânico, fuga
- Modificador de força: -50%

## Mecânicas de Combate

### Sistema de Turnos
1. **Percepção**: Comandante atualiza beliefs sobre campo de batalha
2. **Decisão Tática**: Comandante escolhe estratégia baseada em beliefs
3. **Emissão de Ordens**: Ordens coordenadas enviadas às tropas
4. **Execução**: Tropas processam ordens (sujeito a moral/obediência)
5. **Resolução de Combate**: BattleManager calcula dano e baixas
6. **Atualização de Moral**: Moral afetada por combate e baixas

### Cálculo de Dano
```
Dano_Base = Atacante.troopCount * 0.3
Dano_com_Moral = Dano_Base * (1 + moral_multiplier)
Baixas = (int) Dano_com_Moral
Defensor.troopCount -= Baixas
```

### Condições de Vitória
- Todas as tropas de um time eliminadas (troopCount <= 0)
- Todas as tropas de um time desertaram (morale = Crippled)
- Limite de tempo atingido

## Comunicação e Coordenação Multi-Agente

### Comandante → Tropas
1. **Ordens Táticas**: Attack, Advance, Defend, Retreat
2. **Coordenação por Moral**: Tropas diferentes recebem ordens diferentes
   - Alta moral: Attack (liderar)
   - Normal: Advance (suporte)
   - Baixa moral: Defend (manter posição)
   - Quebrada: Retreat (fugir)

### Tropas → Comandante
1. **Pedidos de Suporte**: Quando saúde < 30% ou moral quebrada
2. **Feedback Implícito**: Através de beliefs compartilhados no BattleManager

### Coordenação Entre Tropas
1. **Formação**: Tropas mantém proximidade com aliados
2. **Inspiração**: Ações heroicas aumentam moral de tropas próximas
3. **Contágio de Moral**: Deserção/pânico pode se espalhar

## Estratégias Emergentes dos Agentes

### Commander Strategy (BDI-Driven)
1. **Sem inimigos**: Defender posições
2. **Inimigos próximos + força suficiente**: Ataque coordenado por moral
3. **Inimigos distantes + força superior**: Avançar
4. **Inimigos próximos + força inferior**: Defender
5. **Moral baixa generalizada**: Retirada tática

### Troop Strategy (BDI-Driven)
1. **Alta moral**: Ataques agressivos, liderança, inspirar aliados
2. **Moral normal**: Seguir ordens, manter formação
3. **Baixa moral**: Hesitação, auto-preservação, pedir suporte
4. **Moral quebrada**: Deserção ou defesa passiva

## Implementação BDI

### Padrão Goal-Plan do Jadex

#### Exemplo: Comandante - Percepção Contínua
```java
@Goal(excludemode=ExcludeMode.Never, recur=true)
public class UpdateSituationalAwarenessGoal {
    @GoalTargetCondition(beliefs="team")
    public boolean checkTarget() {
        // Nunca alcançado - sempre atualiza percepção
        return false;
    }
}

@Plan(trigger=@Trigger(goals=UpdateSituationalAwarenessGoal.class))
public void updateSituationalAwarenessPlan() {
    // Atualiza beliefs: enemyCount, enemiesNearby, totalStrength, etc.
    // Similar ao MemorizePositionsPlan do CleanerWorld
}
```

#### Exemplo: Tropa - Auto-Preservação
```java
@Goal(excludemode=ExcludeMode.Never, recur=true)
public class SelfPreservationGoal {
    @GoalTargetCondition(beliefs={"morale", "troopAmount"})
    public boolean checkTarget() {
        // Ativo quando moral baixa E batalha ativa
        return !(moraleBaixa && battleActive && alive);
    }
}

@Plan(trigger=@Trigger(goals=SelfPreservationGoal.class))
public void selfPreservationPlan() {
    // Deserção, defesa passiva, ou pedir ajuda
}
```

### Estrutura de Classes

```
org.bloodwar/
├── military/
│   ├── agents/
│   │   ├── commander/
│   │   │   └── CommanderAgent.java  (BDI agent)
│   │   └── troop/
│   │       └── TroopAgent.java      (BDI agent)
│   └── types/
│       └── Enums.java               (Morale enum)
├── battle/
│   ├── BattleManager.java           (Singleton service)
│   └── TroopInfo.java               (DTO)
├── scenery/
│   └── Location.java                (Grid-based positioning)
└── util/
    └── GameLogger.java              (Logging)
```

### Dependências

- Jadex BDI v3 Framework (4.0.267)
- Java 11 ou superior
- SLF4J Simple Logger

## Execução

### Configuração Inicial
1. Comandantes são criados automaticamente (alternando times)
2. Tropas são criadas e registradas com BattleManager
3. Batalha inicia automaticamente após registro
4. Goals BDI são disparados para conduzir comportamento

### Comando de Execução
```bash
./gradlew run
```

### Configuração no XML
```xml
<configuration name="Two commanders battle">
    <components>
        <component type="Commander" number="2"/>
        <component type="Troop" number="4"/>
    </components>
</configuration>
```

## Logs e Monitoramento

O sistema gera logs detalhados de:
- **[PERCEPTION]**: Atualização de beliefs do comandante
- **[TACTICS]**: Decisões táticas do comandante
- **[MORALE]**: Mudanças de moral e ajustes
- **[COMBAT]**: Ataques, dano, baixas
- **[SUPPORT REQUEST]**: Pedidos de suporte de tropas
- **[FORMATION ACTION]**: Movimentos de formação
- **[HEROIC ACTION]**: Ações heroicas de tropas

## Vantagens da Arquitetura BDI

1. **Sem Loops Hardcoded**: Comportamento guiado por goals e beliefs
2. **Reativo**: Responde imediatamente a mudanças nas beliefs
3. **Proativo**: Goals dirigem ações dos agentes
4. **Modular**: Fácil adicionar novos goals/plans
5. **Comportamento Emergente**: Táticas complexas emergem de regras simples
6. **Escalável**: Funciona com qualquer número de agentes
7. **Depurável**: Relações goal-plan claras

## Extensões Futuras

1. **Novos Tipos de Agentes**: Archer, Mage, Healer, Cavalry
   - Cada tipo com goals e plans únicos
   - Diferentes mecânicas de combate

2. **Comunicação Direta Agente-Agente**
   - Mensagens FIPA entre agentes
   - Coordenação peer-to-peer
   - Negociação de táticas

3. **Aprendizado e Adaptação**
   - Registrar táticas bem-sucedidas
   - Adaptar estratégia baseado em histórico
   - Aprendizado por reforço

4. **Interface Gráfica**
   - Visualização em tempo real
   - Grid 2D com sprites
   - Indicadores de moral e saúde

5. **Habilidades Especiais**
   - Comandante: Rallying Cry (restaura moral)
   - Tropas Elite: Habilidades únicas
   - Combos entre tipos de tropas

6. **Terreno e Obstáculos**
   - Terreno afeta movimento e combate
   - Posições defensivas (colinas, muralhas)
   - Fog of war (visão limitada)

## Referências

- **CleanerWorld Example**: Padrão de perception plans e goal hierarchies
- **Jadex BDI Documentation**: Goal target conditions, plan triggers
- **BDI Architecture**: Belief-Desire-Intention paradigm aplicado a simulação militar

## Conclusão

Este sistema demonstra a aplicação prática de arquitetura BDI em um contexto de simulação militar multi-agente. A coordenação entre comandantes e tropas emerge naturalmente da interação de goals, beliefs e plans, criando comportamento tático realista sem programação procedural rígida.

**Problema Resolvido**: Eliminamos o "command spam" substituindo threads hardcoded por goals BDI que respondem inteligentemente ao estado do campo de batalha.

## Arquitetura do Sistema

### Componentes Principais

1. **BattleArena**: Agente coordenador que gerencia a arena de batalha
2. **WarriorAgent**: Agente guerreiro com alta resistência e ataques físicos
3. **MageAgent**: Agente mago com ataques mágicos e baixa resistência
4. **HealerAgent**: Agente curandeiro com habilidades de cura e suporte
5. **BattleManager**: Serviço responsável pela lógica de combate

### Características dos Agentes

#### Warrior (Guerreiro)
- **HP**: 150
- **Ataque**: 25-35
- **Defesa**: 15
- **Velocidade**: 8
- **Habilidades**: Ataque Pesado, Defesa Aumentada

#### Mage (Mago)
- **HP**: 80
- **Ataque**: 35-50 (mágico)
- **Defesa**: 5
- **Velocidade**: 12
- **Habilidades**: Bola de Fogo, Raio de Gelo

#### Healer (Curandeiro)
- **HP**: 100
- **Ataque**: 10-20
- **Defesa**: 10
- **Velocidade**: 10
- **Habilidades**: Cura, Proteção Mágica

## Mecânicas de Combate

### Turno de Batalha
1. **Iniciativa**: Ordem baseada na velocidade dos agentes
2. **Ação**: Cada agente escolhe uma ação (atacar, defender, usar habilidade, curar)
3. **Resolução**: Cálculo de dano e efeitos
4. **Status Check**: Verificação de condições de vitória/derrota

### Cálculo de Dano
```
Dano = (Ataque_Base + Random_Bonus) - Defesa_Alvo
Dano_Final = max(1, Dano) // Mínimo 1 de dano
```

### Condições de Vitória
- Todos os agentes de um time são derrotados (HP <= 0)
- Limite de turnos atingido (empate)

## Comunicação Entre Agentes

### Tipos de Mensagens

1. **BATTLE_START**: Início da batalha
2. **TURN_ACTION**: Ação do turno de um agente
3. **DAMAGE_DEALT**: Notificação de dano causado
4. **HEAL_PERFORMED**: Notificação de cura realizada
5. **BATTLE_END**: Fim da batalha

### Protocolo de Comunicação

```
Message Format:
{
  "type": "MESSAGE_TYPE",
  "sender": "agent_id",
  "receiver": "target_id",
  "data": {
    "action": "action_type",
    "value": numerical_value,
    "target": "target_agent_id"
  }
}
```

## Estratégias dos Agentes

### Warrior Strategy
1. Priorizar ataques contra magos (baixa defesa)
2. Usar defesa aumentada quando HP < 50%
3. Proteger curandeiros aliados

### Mage Strategy
1. Atacar inimigos com maior HP
2. Manter distância segura
3. Usar habilidades elementares baseadas na resistência do inimigo

### Healer Strategy
1. Priorizar cura de aliados com HP crítico (< 30%)
2. Usar proteção mágica em situações defensivas
3. Atacar apenas quando não há necessidade de cura

## Implementação

### Estrutura de Classes

```
org.model/
├── agents/
│   ├── BattleArena.java
│   ├── WarriorAgent.java
│   ├── MageAgent.java
│   └── HealerAgent.java
├── services/
│   ├── BattleManager.java
│   └── CommunicationService.java
├── models/
│   ├── AgentStats.java
│   ├── BattleAction.java
│   └── BattleMessage.java
└── utils/
    ├── DamageCalculator.java
    └── BattleLogger.java
```

### Dependências

- Jadex Active Components Framework
- Java 11 ou superior
- Logging framework (SLF4J)

## Execução

### Configuração Inicial
1. Configurar o número de agentes por tipo
2. Definir parâmetros de batalha
3. Inicializar a arena

### Comando de Execução
```bash
./gradlew run --args="warriors=2 mages=2 healers=1"
```

## Logs e Monitoramento

O sistema gera logs detalhados de:
- Ações de cada agente por turno
- Cálculos de dano e cura
- Estados dos agentes
- Resultado final da batalha

## Extensões Futuras

1. **Novos Tipos de Agentes**: Archer, Assassin, Paladin
2. **Sistema de Equipamentos**: Armas e armaduras
3. **Habilidades Avançadas**: Combos e sinergias entre agentes
4. **Interface Gráfica**: Visualização em tempo real das batalhas
5. **Torneios**: Sistema de múltiplas batalhas
6. **IA Avançada**: Algoritmos de aprendizado para estratégias

## Conclusão

Este sistema de batalha multi-agente demonstra os conceitos fundamentais de sistemas multi-agentes, incluindo comunicação, coordenação, e tomada de decisão distribuída usando o framework Jadex.
