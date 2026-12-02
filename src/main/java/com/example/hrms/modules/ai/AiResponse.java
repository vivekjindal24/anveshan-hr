package com.example.hrms.modules.ai;

import lombok.Getter;

import java.util.Collections;
import java.util.List;

@Getter
public class AiResponse {

    private final String answer;

    private final String provider;

    private final List<String> suggestedActions;

    private final List<AiAction> actions;

    public AiResponse(String answer, String provider, List<String> suggestedActions) {
        this(answer, provider, suggestedActions, Collections.<AiAction>emptyList());
    }

    public AiResponse(String answer, String provider, List<String> suggestedActions, List<AiAction> actions) {
        this.answer = answer;
        this.provider = provider;
        this.suggestedActions = suggestedActions == null ? Collections.<String>emptyList() : suggestedActions;
        this.actions = actions == null ? Collections.<AiAction>emptyList() : actions;
    }
}
