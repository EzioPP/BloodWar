# 🎮 BloodWar - Sistema Multi-Agente BDI para Simulação de Batalhas

## 📋 Sobre o Projeto

**BloodWar** é um simulador de batalhas baseado em turnos que implementa um **sistema multi-agente inteligente** usando a arquitetura **BDI (Belief-Desire-Intention)** através do framework **Jadex 4.0**. O projeto demonstra como agentes autônomos podem coordenar táticas militares complexas, tomar decisões baseadas em crenças dinâmicas e exibir comportamentos emergentes realistas em um campo de batalha.

### 🎯 Objetivos Principais

- Demonstrar a arquitetura **BDI** em um cenário de simulação tática
- Implementar **coordenação multi-agente** sem controle centralizado rígido
- Simular **comportamentos emergentes** baseados em regras simples
- Modelar **moral dinâmica** e seu impacto na tomada de decisão
- Integrar **percepção ambiental** (terreno) nas decisões táticas

---

## 🧠 Arquitetura BDI

### O que é BDI?

A arquitetura **BDI (Belief-Desire-Intention)** é um modelo de raciocínio prático para agentes inteligentes que separa:

1. **Beliefs (Crenças)** - Conhecimento sobre o mundo
2. **Desires (Desejos)** - Objetivos a alcançar  
3. **Intentions (Intenções)** - Planos escolhidos para alcançar objetivos

### Por que BDI?

✅ **Reativo** - Responde imediatamente a mudanças no ambiente  
✅ **Proativo** - Agentes tomam iniciativa para alcançar objetivos  
✅ **Modular** - Fácil adicionar novos comportamentos  
✅ **Declarativo** - Comportamento emerge de regras, não de código procedural  
✅ **Escalável** - Funciona com qualquer número de agentes  

---

## 🏗️ Estrutura do Sistema Multi-Agente

### Tipos de Agentes

#### 1. 👑 **Commander Agent** (Comandante)
Agente de alto nível responsável pela estratégia de equipe.

**Crenças Principais:**
```java
@Belief int enemyCount = 0;                    // Quantos inimigos visíveis
@Belief boolean enemiesNearby = false;         // Inimigos próximos (≤8 células)
@Belief int totalFriendlyStrength = 0;         // Poder de combate total aliado
@Belief int totalEnemyStrength = 0;            // Poder de combate inimigo
@Belief double averageAllyHealth = 1.0;        // Saúde média das tropas
```

**Objetivos (Goals):**
1. **UpdateSituationalAwarenessGoal** - Percepção contínua do campo de batalha
2. **ManageBattleTactics** - Decisões táticas baseadas no estado da batalha
3. **MaintainTroopMoraleGoal** - Gerenciamento da moral das tropas

**Comportamentos:**
- 🔍 **Percepção contínua** - Atualiza crenças sobre inimigos, força, moral
- 🎯 **Decisões táticas** - Emite ordens coordenadas (Attack, Advance, Defend, Retreat)
- 🤝 **Coordenação por moral** - Tropas de alta moral lideram, moral baixo recua
- ⏰ **Sistema de cooldown** - Previne spam de ordens (3s entre ordens repetidas)

#### 2. ⚔️ **Troop Agent** (Tropa)
Agente individual representando uma unidade militar com autonomia tática.

**Crenças Principais:**
```java
@Belief int troopAmount = 10;                  // Soldados restantes (saúde)
@Belief Morale morale = Morale.Normal;         // Nível de moral
@Belief String currentOrder = "Idle";          // Ordem atual do comandante
@Belief Location position;                     // Posição no grid
@Belief TerrainType currentTerrain;            // Terreno atual
@Belief List<IComponentIdentifier> nearbyAllies; // Aliados próximos
```

**Objetivos (Goals):**
1. **SurviveGoal** - Sobreviver à batalha (prioridade máxima)
2. **FollowOrdersGoal** - Executar ordens do comandante
3. **SelfPreservationGoal** - Auto-preservação quando ferido/desmoralizado
4. **HeroicActionGoal** - Ações heroicas quando moral exaltado
5. **MaintainFormationGoal** - Manter formação com aliados
6. **RequestSupportGoal** - Pedir ajuda quando crítico
7. **SeekHighGroundGoal** - Buscar terreno elevado (vantagem tática)
8. **SeekCoverGoal** - Buscar cobertura quando ferido
9. **ShareIntelligenceGoal** - Compartilhar informações com aliados

**Tipos de Tropas:**
- 🗡️ **Infantry** (Infantaria) - Equilibrada
- 🏹 **Archer** (Arqueiro) - Alto ataque, baixa defesa
- 🛡️ **Heavy** (Pesada) - Alta defesa, movimento lento
- 🐎 **Cavalry** (Cavalaria) - Alta mobilidade
- 🏰 **Siege** (Cerco) - Dano massivo, vulnerável

---

## 💭 Sistema de Moral

A **moral** é um sistema dinâmico que afeta profundamente o comportamento das tropas:

| Moral     | Obediência | Modificador de Força | Comportamento                          |
|-----------|------------|----------------------|----------------------------------------|
| **Exalted**   | 95%        | +50%                 | 🌟 Cargas heroicas, inspira aliados    |
| **High**      | 85%        | +25%                 | ⚡ Agressivo, entusiasmado             |
| **Normal**    | 90%        | 0%                   | ✓ Desempenho padrão                    |
| **Low**       | 45%        | -25%                 | 😰 Hesitação, pedidos de suporte       |
| **Crippled**  | 15%        | -50%                 | 💔 Deserção, pânico, fuga              |

### Como a Moral Afeta o BDI

```java
// Tropas verificam moral antes de obedecer ordens
private boolean checkMoraleObedience() {
    double chance = switch(morale) {
        case Exalted -> 0.95;   // 95% de obedecer
        case High -> 0.85;
        case Normal -> 0.90;
        case Low -> 0.45;       // Apenas 45%!
        case Crippled -> 0.15;  // Quase sempre desobedece
    };
    return Math.random() < chance;
}

// Moral baixa ativa objetivo de auto-preservação
@Goal
public class SelfPreservationGoal {
    @GoalTargetCondition(beliefs={"morale", "troopAmount"})
    public boolean checkTarget() {
        // Ativo quando moral baixa ou muito ferido
        return !(morale == Morale.Low || healthPercent < 0.3);
    }
}
```

### Mudanças de Moral

**Aumenta moral:**
- ✅ Vencer combate
- ✅ Ver aliado em ação heroica (efeito de rally)
- ✅ Receber reforços

**Diminui moral:**
- ❌ Perder combate
- ❌ Sofrer baixas
- ❌ Ver aliados sendo eliminados
- ❌ Lutar contra odds esmagadoras

---

## 🗺️ Sistema de Terreno

O campo de batalha possui **diferentes tipos de terreno** que afetam o combate:

| Terreno | Símbolo | Ataque | Defesa | Movimento | Características |
|---------|---------|--------|--------|-----------|-----------------|
| **Plains** (Planície) | `.` | 0 | 0 | Normal | Neutro |
| **Hill** (Colina) | `^` | +3 | +2 | -1 | 🏔️ Vantagem de altura |
| **Forest** (Floresta) | `♣` | -1 | +4 | -1 | 🌲 Cobertura excelente |
| **River** (Rio) | `≈` | -2 | -1 | -2 | 💧 Dificulta movimento |
| **Swamp** (Pântano) | `~` | -2 | -2 | -3 | 🐊 Penalidade severa |

### Objetivos Táticos de Terreno

```java
// Tropas buscam terreno elevado quando atacando
@Goal
public class SeekHighGroundGoal {
    @GoalTargetCondition(beliefs={"currentTerrain", "nearestHill", "currentOrder"})
    public boolean checkTarget() {
        // Buscar colina quando:
        // - Ordem é Attack/Advance (ofensiva)
        // - Não está em colina
        // - Há colina próxima
        boolean shouldSeek = currentOrder.equals("Attack") && 
                            currentTerrain != HILL && 
                            nearestHill != null;
        return !shouldSeek;
    }
}

// Tropas buscam cobertura quando feridas
@Goal
public class SeekCoverGoal {
    @GoalTargetCondition(beliefs={"currentTerrain", "morale", "troopAmount"})
    public boolean checkTarget() {
        double health = troopAmount / 10.0;
        // Buscar floresta quando ferido ou moral baixa
        boolean shouldSeek = (health < 0.4 || morale == Morale.Low) && 
                            currentTerrain != FOREST;
        return !shouldSeek;
    }
}
```

---

## 🤝 Comunicação Multi-Agente

### Sistema de Mensagens

As tropas comunicam-se **diretamente** entre si (sem passar pelo comandante):

#### 1. **Squad Formation** (Formação de Esquadrão)
```java
// Tropa convida aliados próximos para esquadrão
SquadInviteMessage message = new SquadInviteMessage(
    agent.getId(), 
    position, 
    isLeader
);
```

#### 2. **Help Requests** (Pedidos de Ajuda)
```java
// Tropa ferida pede ajuda
HelpRequestMessage message = new HelpRequestMessage(
    agent.getId(),
    position,
    healthPercent,
    morale,
    "Low health or morale"
);
```

#### 3. **Enemy Intelligence** (Inteligência Inimiga)
```java
// Tropa compartilha posição inimiga
EnemySpottedMessage message = new EnemySpottedMessage(
    agent.getId(),
    enemyId,
    enemyPosition,
    enemyStrength
);
```

#### 4. **Rally Points** (Pontos de Encontro)
```java
// Líder de esquadrão define ponto de encontro
RallyPointMessage message = new RallyPointMessage(
    agent.getId(), 
    rallyPoint, 
    "Regroup for attack"
);
```

### Comportamentos Emergentes

A comunicação entre agentes gera **comportamentos emergentes** não programados explicitamente:

✨ **Formação espontânea** - Tropas se agrupam naturalmente  
✨ **Suporte mútuo** - Tropas saudáveis auxiliam feridas  
✨ **Compartilhamento de inteligência** - Informação se espalha pela rede  
✨ **Coordenação de esquadrão** - Pequenos grupos coordenam ataques  

---

## ⚙️ Padrões BDI Implementados

### 1. Padrão de Percepção (Perception Pattern)

Inspirado no `MemorizePositionsPlan` do CleanerWorld:

```java
@Goal(excludemode=ExcludeMode.Never, recur=true)
public class UpdateSituationalAwarenessGoal {
    @GoalTargetCondition(beliefs="team")
    public boolean checkTarget() {
        return false; // NUNCA alcançado - sempre ativo
    }
}

@Plan(trigger=@Trigger(goals=UpdateSituationalAwarenessGoal.class))
public void updateSituationalAwarenessPlan() {
    // Atualiza crenças continuamente
    List<TroopInfo> friendlies = bm.getFriendlyTroops(team);
    List<TroopInfo> enemies = bm.getVisibleEnemies(team);
    
    setEnemyCount(enemies.size());
    setTotalFriendlyStrength(calculateStrength(friendlies));
    setEnemiesNearby(checkProximity(friendlies, enemies));
}
```

### 2. Padrão de Goal Target Condition

**Regra de Ouro:**
- Retorne `true` quando o objetivo está **ALCANÇADO** (plano deve PARAR)
- Retorne `false` quando o objetivo **NÃO está alcançado** (plano deve EXECUTAR)

```java
@GoalTargetCondition(beliefs={"enemyCount", "battleActive"})
public boolean checkTarget() {
    // Objetivo NÃO alcançado = plano deve executar
    boolean shouldExecutePlan = battleActive && enemyCount > 0;
    
    // Retorna o OPOSTO
    return !shouldExecutePlan; // false = executa, true = para
}
```

### 3. Padrão de Hierarquia de Objetivos

```
SurviveGoal (Prioridade Máxima)
  ├── SelfPreservationGoal (Ativo quando ferido/baixa moral)
  │     └── Plan: desert(), hideAndDefend(), seekCover()
  │
  ├── FollowOrdersGoal (Dever militar)
  │     └── Plan: attack(), advance(), defend(), retreat()
  │
  ├── HeroicActionGoal (Apenas moral Exalted)
  │     └── Plan: heroicCharge(), inspireTroops()
  │
  └── MaintainFormationGoal (Coesão tática)
        └── Plan: adjustFormationPosition()
```

### 4. Padrão de Decisão Tática

```java
@Plan(trigger=@Trigger(goals=ManageBattleTactics.class))
public void manageBattleTacticsPlan() {
    // Usa CRENÇAS, não consultas diretas
    if (enemiesNearby) {
        // Ataque coordenado por moral
        issueCoordinatedAttack();
    } else if (totalFriendlyStrength >= totalEnemyStrength * 0.8) {
        issueOrderToAllTroops("Advance");
    } else {
        issueOrderToAllTroops("Defend");
    }
}
```

---

## 🎯 Ordens e Comportamentos

### Attack (Atacar)
```java
- Procura inimigo mais próximo dentro de 5 células
- Simula combate (calcula dano com modificadores)
- Se não há inimigo no alcance → auto-advance
```

### Advance (Avançar)
```java
- Move em direção ao inimigo mais próximo
- Movimento baseado em grid (1 célula por vez)
- Usado para fechar distância
```

### Defend (Defender)
```java
- Mantém posição atual
- Sem movimento
- Padrão quando não há inimigos visíveis
```

### Retreat (Recuar)
```java
- Move em direção à zona de desdobramento
- Time 0 recua para oeste, Time 1 para leste
- Usado para tropas quebradas/danificadas
```

### Ataque Coordenado

Quando inimigos estão próximos, o comandante coordena baseado em **moral**:

```java
Exalted/High morale  → "Attack"   (lideram a carga)
Normal morale        → "Advance"  (dão suporte)
Low morale           → "Defend"   (mantém posição)
Crippled morale      → "Retreat"  (fogem)
```

---

## 🔧 Tecnologias Utilizadas

- **Java 11** - Linguagem principal
- **Jadex 4.0.267** - Framework BDI multi-agente
- **Gradle** - Build system
- **SLF4J** - Logging

### Dependências Principais

```kotlin
dependencies {
    implementation("org.activecomponents.jadex:jadex-distribution-standard:4.0.267")
    implementation("org.activecomponents.jadex:jadex-kernel-bdiv3:4.0.267")
    implementation("org.slf4j:slf4j-simple:2.0.16")
}
```

---

## 🚀 Como Executar

### Pré-requisitos
- **Java 11** ou superior instalado
- **Gradle** (incluído via wrapper - não precisa instalar)
- Terminal/Console (Linux, macOS, Windows)

### Instalação

1. **Clone o repositório:**
```bash
git clone https://github.com/EzioPP/BloodWar.git
cd BloodWar
```

2. **Verifique a versão do Java:**
```bash
java -version
# Deve mostrar Java 11 ou superior
```

### Execução

#### Método 1: Executar diretamente (Recomendado)

**Linux/macOS:**
```bash
./gradlew run
```

**Windows:**
```cmd
gradlew.bat run
```

#### Método 2: Compilar e executar separadamente

**Linux/macOS:**
```bash
# 1. Compilar o projeto
./gradlew build

# 2. Executar o JAR gerado
java -jar build/libs/bloodwar-1.0-SNAPSHOT.jar
```

**Windows:**
```cmd
# 1. Compilar o projeto
gradlew.bat build

# 2. Executar o JAR gerado
java -jar build\libs\bloodwar-1.0-SNAPSHOT.jar
```

#### Método 3: Com logs detalhados

**Linux/macOS:**
```bash
# Ver apenas logs de percepção, táticas e moral
./gradlew run 2>&1 | grep -E '\[PERCEPTION\]|\[TACTICS\]|\[MORALE\]'

# Ver todos os logs de combate
./gradlew run 2>&1 | grep -E '\[COMBAT\]'

# Ver eventos heroicos
./gradlew run 2>&1 | grep -E 'HEROIC|CRITICAL|RALLY'
```

**Windows (PowerShell):**
```powershell
# Ver apenas logs específicos
gradlew.bat run 2>&1 | Select-String -Pattern "PERCEPTION|TACTICS|MORALE"
```

### Configurações Opcionais

#### Ajustar número de tropas

Edite o arquivo `src/main/java/org/bloodwar/Main.java`:

```java
// Linha ~35-40
// Altere o número de tropas criadas (padrão: 10 por time)
for (int i = 0; i < 10; i++) {  // Mude este número
    IComponentIdentifier troop = platform.createComponent(...);
}
```

#### Desabilitar logs de debug

Edite `src/main/resources/simplelogger.properties`:

```properties
# Mudar de DEBUG para INFO
org.slf4j.simpleLogger.defaultLogLevel=INFO
```

### Saída Esperada

```
╔═══════════════════════════════════════════════════════╗
║           ⚔️  BLOODWAR BATTLEFIELD ⚔️            ║
╚═══════════════════════════════════════════════════════╝

  Turn: 5  │  Team 0: 8 units (62 soldiers)  │  Team 1: 7 units (54 soldiers)

┌─ RECENT EVENTS ───────────────────────────────────────┐
  ⚔️  TroopAgent@123 (🗡️) defeated TroopAgent@456 (🏹) (-3 casualties)
  🛡️  TroopAgent@789 (🛡️) defended against TroopAgent@321 (-1 casualties)
  🎯 TroopAgent@654 flanks TroopAgent@987 (+2 attack)
  📣 TroopAgent@741 RALLIES nearby allies! (morale boost)
└───────────────────────────────────────────────────────┘

┌─ 🗺️  BATTLEFIELD MAP ──────────────────────────────┐
│ . . . ^ ^ . . . . . . . . . . . . . . . . . . . . . │
│ . . ● ^ ^ ♣ ♣ . . . . . . . . . . . . . . . . . ● . │
│ . ● . . ♣ ♣ ♣ . . . ≈ ≈ ≈ . . . . ● . . . . . . . . │
│ . . . . . ♣ . . . . ≈ ~ ≈ . . ● . . . . . . . . . . │
└───────────────────────────────────────────────────┘
```

### Solução de Problemas

#### ❌ Erro: "JAVA_HOME não está definido"

**Linux/macOS:**
```bash
# Encontre o caminho do Java
which java
# ou
/usr/libexec/java_home -V  # macOS apenas

# Defina JAVA_HOME
export JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64  # Ajuste o caminho
export PATH=$JAVA_HOME/bin:$PATH
```

**Windows:**
```cmd
# Abra "Variáveis de Ambiente" e adicione:
# JAVA_HOME = C:\Program Files\Java\jdk-11
# Adicione %JAVA_HOME%\bin ao PATH
```

#### ❌ Erro: "Permission denied: ./gradlew"

**Linux/macOS:**
```bash
chmod +x gradlew
./gradlew run
```

#### ❌ Erro: "Could not find or load main class"

```bash
# Limpe e recompile
./gradlew clean build
./gradlew run
```

#### ❌ Batalha não inicia / Agentes não fazem nada

Verifique os logs para:
```bash
# Deve aparecer:
[COMMANDER INIT] Commander 0 starting initialization
[COMMANDER INIT] Commander 0 starting battle!
```

Se não aparecer, aumente o delay em `Main.java`:
```java
Thread.sleep(3000);  // Aumente para 3000ms
```

#### 🐌 Performance lenta

Reduza o número de tropas em `Main.java` ou aumente o intervalo entre turnos em `BattleManager.java`:
```java
Thread.sleep(2000);  // Aumente para 3000 ou 5000
```

### Atalhos Úteis

```bash
# Limpar build anterior
./gradlew clean

# Compilar sem executar
./gradlew build

# Ver tarefas disponíveis
./gradlew tasks

# Executar testes (se houver)
./gradlew test

# Gerar JAR executável
./gradlew jar
```

---

## 📊 Estrutura do Projeto

```
BloodWar/
├── src/main/java/org/bloodwar/
│   ├── Main.java                          # Ponto de entrada
│   ├── battle/
│   │   ├── BattleManager.java            # Gerenciador central
│   │   ├── TroopInfo.java                # Estado das tropas
│   │   ├── CommanderInfo.java            # Estado dos comandantes
│   │   └── CombatModifiers.java          # Sistema de combate
│   ├── military/
│   │   ├── agents/
│   │   │   ├── commander/
│   │   │   │   └── CommanderAgent.java   # Agente BDI Comandante
│   │   │   └── troop/
│   │   │       ├── TroopAgent.java       # Agente BDI Tropa
│   │   │       └── messages/             # Mensagens inter-agente
│   │   └── types/
│   │       ├── Enums.java                # Tipos (Moral, etc)
│   │       └── TroopType.java            # Tipos de tropas
│   ├── scenery/
│   │   ├── Location.java                 # Sistema de coordenadas
│   │   ├── Map.java                      # Mapa do campo de batalha
│   │   ├── TerrainMap.java               # Geração de terreno
│   │   ├── TerrainType.java              # Tipos de terreno
│   │   └── TerrainTile.java              # Tile individual
│   └── util/
│       └── GameLogger.java               # Sistema de logging
├── docs/
│   ├── BDI_IMPLEMENTATION_GUIDE.md       # Guia detalhado BDI
│   ├── QUICK_REFERENCE_BDI.md            # Referência rápida
│   ├── TERRAIN_SYSTEM.md                 # Sistema de terreno
│   └── AGENT_COMMUNICATION_GUIDE.md      # Comunicação entre agentes
└── build.gradle.kts                      # Configuração do projeto
```

---

## 📚 Conceitos-Chave de BDI

### 1. Beliefs (Crenças)
Representam o **conhecimento do agente sobre o mundo**:
- Estado atual do campo de batalha
- Posição de aliados e inimigos
- Saúde e moral próprios
- Terreno circundante

### 2. Desires/Goals (Desejos/Objetivos)
Representam **o que o agente quer alcançar**:
- Sobreviver
- Seguir ordens
- Manter formação
- Buscar vantagem tática

### 3. Intentions/Plans (Intenções/Planos)
Representam **como alcançar os objetivos**:
- Atacar inimigos
- Buscar cobertura
- Pedir ajuda
- Inspirar aliados

### 4. Goal Target Conditions
Determinam **quando um objetivo está ativo**:
```java
return false; // Objetivo NUNCA alcançado (sempre ativo)
return true;  // Objetivo ALCANÇADO (plano para)
return !(condição); // Ativo ENQUANTO condição for verdadeira
```

---

## 🎓 Recursos de Aprendizado

### Documentação Interna
1. **BDI_IMPLEMENTATION_GUIDE.md** - Guia completo de implementação BDI
2. **QUICK_REFERENCE_BDI.md** - Referência rápida de objetivos e planos
3. **AGENT_COMMUNICATION_GUIDE.md** - Sistema de mensagens
4. **TERRAIN_SYSTEM.md** - Mecânicas de terreno

### Conceitos Demonstrados
- ✅ Arquitetura BDI com Jadex
- ✅ Coordenação multi-agente
- ✅ Comportamentos emergentes
- ✅ Sistemas dinâmicos de crença
- ✅ Hierarquia de objetivos
- ✅ Comunicação inter-agente
- ✅ Percepção ambiental
- ✅ Tomada de decisão baseada em estado

---

## 🐛 Debugging

### Logs Importantes

```bash
# Percepção do comandante
[PERCEPTION] Commander 0: enemies=3, nearby=true, strength=25/18

# Decisões táticas
[TACTICS] Commander 0 making tactical decisions
[TACTICS] Commander 0: Coordinated attack - 3 attack, 2 support, 1 retreat

# Sistema de cooldown
[COOLDOWN] Commander 0: Skipping duplicate 'Attack' order

# Moral das tropas
[MORALE] Commander 0: 2 troops with low morale, adjusting tactics

# Pedidos de suporte
[SUPPORT REQUEST] TroopAgent@abc requesting support! Health: 2/10

# Combate
[COMBAT] TroopAgent@xyz attacking TroopAgent@123 at distance 4
💥 CRITICAL HIT! ⚔️  TroopAgent@xyz defeated TroopAgent@123 (-4 casualties)

# Ações heroicas
[HEROIC ACTION] TroopAgent@def leading heroic charge!
```

### Checklist de Testes

- [ ] Sem spam de ordens (máx 1 a cada 3s)
- [ ] Logs de [PERCEPTION] aparecem regularmente
- [ ] Comandante emite ordens variadas (Attack, Advance, Defend, Retreat)
- [ ] Tropas com morais diferentes recebem ordens diferentes
- [ ] Pedidos de suporte quando tropas feridas
- [ ] Ações heroicas com moral alta
- [ ] Deserção com moral quebrada
- [ ] Manutenção de formação visível

---

## 🔬 Comportamentos Emergentes Observados

### 1. Flanqueamento Natural
Tropas sem programação explícita de flanquear acabam cercando inimigos devido a:
- Objetivo de buscar terreno vantajoso
- Manutenção de formação
- Movimento independente

### 2. Efeito Dominó de Moral
- Uma tropa em fuga afeta moral de aliados próximos
- Vitória heroica pode causar efeito de rally
- Moral se espalha pela rede social

### 3. Formação Dinâmica
- Tropas mantêm distância ótima automaticamente
- Formação se adapta ao terreno
- Esquadrões emergem naturalmente

### 4. Táticas Adaptativas
- Tropas feridas recuam para floresta
- Atacantes buscam colinas
- Defensores escolhem terreno favorável

---

## 👥 Contribuindo

Este projeto é um exemplo acadêmico de sistemas multi-agente BDI. Sugestões e melhorias são bem-vindas!

### Ideias para Extensão

1. **Novos Tipos de Agente**
   - Scout (Batedor) - Explora e reporta
   - Healer (Curandeiro) - Restaura tropas
   - Mage (Mago) - Habilidades especiais

2. **Coordenação Avançada**
   - Manobras de flanqueamento programadas
   - Táticas de pinça
   - Retiradas coordenadas

3. **Aprendizado**
   - Rastrear táticas bem-sucedidas
   - Adaptar estratégia baseada em histórico
   - Memória de batalhas anteriores

4. **Interface Gráfica**
   - Visualização em tempo real
   - Controle interativo
   - Análise pós-batalha

---

## 📄 Licença

Este projeto é fornecido como material educacional para estudo de sistemas multi-agente e arquitetura BDI.

---

## 🙏 Agradecimentos

- **Jadex Team** - Framework BDI excelente
- **CleanerWorld Example** - Inspiração para padrões BDI
- Comunidade de IA e Sistemas Multi-Agente

---

## 📞 Contato

Para dúvidas sobre implementação BDI ou sistemas multi-agente, consulte a documentação em `/docs` ou os exemplos comentados no código.

---

**Desenvolvido com ⚔️ para demonstrar o poder da arquitetura BDI em simulações táticas**
