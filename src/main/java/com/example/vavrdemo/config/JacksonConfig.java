package com.example.vavrdemo.config;

import io.vavr.jackson.datatype.VavrModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public final class JacksonConfig {

    // Boot adds every JacksonModule bean to its JsonMapper.
    @Bean
    VavrModule vavrModule() {
        return new VavrModule(emptyCollectionsForNull());
    }

    private VavrModule.Settings emptyCollectionsForNull() {
        return new VavrModule.Settings().deserializeNullAsEmptyCollection(true);
    }
}
