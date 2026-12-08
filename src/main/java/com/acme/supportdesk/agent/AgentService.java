package com.acme.supportdesk.agent;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.dto.AgentResponse;
import com.acme.supportdesk.common.NotFoundException;

@Service
@Transactional(readOnly = true)
public class AgentService {

    private final AgentRepository agents;

    public AgentService(AgentRepository agents) {
        this.agents = agents;
    }

    public List<AgentResponse> listAll() {
        return agents.findAll().stream().map(AgentResponse::from).toList();
    }

    public AgentResponse get(Long id) {
        return agents.findById(id)
                .map(AgentResponse::from)
                .orElseThrow(() -> new NotFoundException("Agent", id));
    }
}
