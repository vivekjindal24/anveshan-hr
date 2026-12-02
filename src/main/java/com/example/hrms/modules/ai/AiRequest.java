package com.example.hrms.modules.ai;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class AiRequest {

    private String prompt;

    private String capability = "GENERAL";

    private Map<String, Object> context;
}
