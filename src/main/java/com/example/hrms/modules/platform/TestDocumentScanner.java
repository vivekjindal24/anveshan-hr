package com.example.hrms.modules.platform;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("test")
public class TestDocumentScanner implements DocumentScanner {

    @Override
    public void scan(byte[] content) {
    }
}
