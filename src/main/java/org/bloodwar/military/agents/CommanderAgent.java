package org.bloodwar.military.agents;

import jadex.bdiv3.annotation.Belief;
import jadex.bdiv3.annotation.Goal;
import jadex.bdiv3.annotation.Plan;
import jadex.bdiv3.annotation.PlanBody;
import jadex.bridge.IComponentIdentifier;
import jadex.bridge.IInternalAccess;
import jadex.bridge.component.IMessageFeature;
import jadex.micro.annotation.Agent;
import jadex.micro.annotation.AgentMessageArrived;
import jadex.micro.annotation.OnMessage;

import java.util.HashMap;
import java.util.Map;

@Agent
public class CommanderAgent {
    @Agent
    protected IInternalAccess agent;

    @Belief
    protected String[] orders = {"Attack", "Defend", "Retreat"};
    @Belief
    protected int troops;
    @Belief
    protected int[] troopsHealth;
    @Belief
    protected int enemyForces;


    @Goal
    public class WinWarGoal {

    }
    @Plan
    public class IssueOrdersPlan {
        @PlanBody
        public void execute() {
            for (String order : orders) {
            }
        }
    }


    public void sendOrder(int order, IComponentIdentifier[] troopIds) {
        // Send order to soldier agents
        System.out.println("Comandante ordena: " + orders[order]);
        Map<String, Object> message = new HashMap<>();
        message.put("performative", "request");
        message.put("content", orders[order]);
        message.put("sender", agent.getId());
        agent.getFeature(IMessageFeature.class).sendMessage(message, troopIds);
    }


}
