package com.example.hrms.modules.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@ConditionalOnProperty(prefix = "app.ai", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoopAiAssistant implements AiAssistant {

    @Override
    public String provider() {
        return "HOOK-ONLY";
    }

    @Override
    public AiResponse respond(AiRequest request) {
        String answer = String.format(
                "AI provider is not configured. Registered capability '%s' received prompt: %s",
                request.getCapability(), request.getPrompt());
        return new AiResponse(answer, provider(), Arrays.asList(
                "Configure app.ai.enabled=true and app.ai.endpoint to enable a live provider",
                "Wire NAVOS-style agent actions through AiAssistant implementation",
                "Wire Bella-style employee helpdesk through AiAssistant implementation"));
    }
}
