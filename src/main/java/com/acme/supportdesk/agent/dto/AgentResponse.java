package com.acme.supportdesk.agent.dto;

import com.acme.supportdesk.agent.Agent;

public record AgentResponse(Long id, String name, String email, boolean active) {

    public static AgentResponse from(Agent agent) {
        return new AgentResponse(agent.getId(), agent.getName(), agent.getEmail(), agent.isActive());
    }
}
