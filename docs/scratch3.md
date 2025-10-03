# Sistema de Batalha Multi-Agente com Jadex

## Visão Geral

Este projeto implementa um sistema de batalha multi-agente usando o framework Jadex. O sistema simula combates entre diferentes tipos de agentes com características e habilidades distintas.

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
