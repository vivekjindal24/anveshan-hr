package com.example.hrms.modules.integrations;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingIntegrationConnector implements IntegrationConnector {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingIntegrationConnector.class);

    @Override
    public boolean supports(String type) {
        return type != null && (type.contains("BIOMETRIC") || type.contains("BANK")
                || type.contains("ERP") || type.contains("RECRUIT") || type.contains("WEBHOOK"));
    }

    @Override
    public String sync(IntegrationConfig config) {
        LOG.info("Integration sync requested: type={} name={} endpoint={}",
                config.getType(), config.getName(), config.getEndpoint());
        return "SYNC_REQUESTED";
    }
}
