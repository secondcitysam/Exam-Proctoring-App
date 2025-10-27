// src/main/java/com/ExamSeure102/config/MLClientConfig.java
package com.ExamSeure102.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class MLClientConfig {
    @Bean(name = "mlRestTemplate")
    public RestTemplate mlRestTemplate() {
        return new RestTemplate();
    }
}
