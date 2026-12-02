package com.example.hrms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@Profile("web")
public class Jackson2HttpMessageConverters implements WebMvcConfigurer {

    private final ObjectMapper objectMapper;

    public Jackson2HttpMessageConverters(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        MappingJackson2HttpMessageConverter jackson2Converter = converters.stream()
                .filter(MappingJackson2HttpMessageConverter.class::isInstance)
                .map(MappingJackson2HttpMessageConverter.class::cast)
                .findFirst()
                .orElseGet(() -> new MappingJackson2HttpMessageConverter(objectMapper));
        converters.remove(jackson2Converter);
        converters.add(0, jackson2Converter);
    }
}
