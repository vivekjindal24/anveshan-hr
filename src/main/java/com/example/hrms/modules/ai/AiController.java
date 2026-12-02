package com.example.hrms.modules.ai;

import com.example.hrms.common.TenantContext;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiAssistant assistant;
    private final AiInteractionRepository repository;

    public AiController(AiAssistant assistant, AiInteractionRepository repository) {
        this.assistant = assistant;
        this.repository = repository;
    }

    @GetMapping("/capabilities")
    public Map<String, Object> capabilities() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("provider", assistant.provider());
        result.put("capabilities", new String[]{
                "HR_POLICY_QA", "LEAVE_ASSISTANT", "PAYROLL_EXPLAINER",
                "ONBOARDING_CHECKLIST", "EMPLOYEE_HELPDESK", "ANALYTICS_NARRATION",
                "NAVOS_AGENT_ACTIONS", "BELLA_EMPLOYEE_HELPDESK"});
        return result;
    }

    @PostMapping("/assist")
    public AiResponse assist(@RequestBody AiRequest request) {
        AiResponse response = assistant.respond(request);
        AiInteraction interaction = new AiInteraction();
        interaction.setCapability(request.getCapability());
        interaction.setPrompt(request.getPrompt());
        interaction.setAnswer(response.getAnswer());
        interaction.setProvider(response.getProvider());
        interaction.setTenantId(TenantContext.currentTenant());
        repository.save(interaction);
        return response;
    }

    @GetMapping("/interactions")
    public List<AiInteraction> interactions(@RequestParam(required = false) String capability) {
        if (capability == null || capability.trim().isEmpty()) {
            return repository.findByTenantId(TenantContext.currentTenant());
        }
        return repository.findByTenantIdAndCapability(TenantContext.currentTenant(), capability);
    }
}
