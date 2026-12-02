package com.example.hrms.modules.ai;

public interface AiAssistant {

    String provider();

    AiResponse respond(AiRequest request);
}
