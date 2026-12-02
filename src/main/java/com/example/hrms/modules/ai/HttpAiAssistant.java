package com.example.hrms.modules.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnExpression("'${app.ai.enabled:false}' == 'true' && '${app.ai.provider:HTTP}' == 'HTTP'")
public class HttpAiAssistant implements AiAssistant {

    @Value("${app.ai.endpoint:}")
    private String endpoint;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String provider() {
        return "HTTP";
    }

    @Override
    @SuppressWarnings("unchecked")
    public AiResponse respond(AiRequest request) {
        if (endpoint == null || endpoint.trim().isEmpty()) {
            throw new IllegalStateException("app.ai.endpoint must be configured when AI is enabled");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("prompt", request.getPrompt());
        payload.put("capability", request.getCapability());
        payload.put("context", request.getContext() == null ? Collections.emptyMap() : request.getContext());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> response = restTemplate.postForObject(
                endpoint, new HttpEntity<>(payload, headers), Map.class);
        String answer = response == null ? "" : String.valueOf(response.getOrDefault("answer", ""));
        Object actions = response == null ? null : response.get("suggestedActions");
        List<String> suggestions = toStringList(actions);
        return new AiResponse(answer, provider(), suggestions, toActions(response == null ? null : response.get("actions")));
    }

    private List<String> toStringList(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return result;
    }

    private List<AiAction> toActions(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<AiAction> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) item;
                String label = value(map.get("label"));
                String route = value(map.get("route"));
                String kind = value(map.get("kind"));
                if (!label.isEmpty() && !route.isEmpty()) {
                    result.add(new AiAction(label, route, kind.isEmpty() ? "navigate" : kind));
                }
            } else if (item != null) {
                String label = String.valueOf(item);
                result.add(new AiAction(label, label, "navigate"));
            }
        }
        return result;
    }

    private String value(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
