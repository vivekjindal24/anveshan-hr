package com.example.hrms.modules.integrations;

public interface IntegrationConnector {

    boolean supports(String type);

    String sync(IntegrationConfig config);
}
