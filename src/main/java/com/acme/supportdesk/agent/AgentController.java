package com.acme.supportdesk.agent;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.acme.supportdesk.agent.dto.AgentResponse;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public List<AgentResponse> list() {
        return agentService.listAll();
    }

    @GetMapping("/{id}")
    public AgentResponse get(@PathVariable Long id) {
        return agentService.get(id);
    }
}
