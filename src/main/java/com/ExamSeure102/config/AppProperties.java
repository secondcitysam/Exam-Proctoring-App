package com.ExamSeure102.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /**
     * The public base URL of your Spring app, used to build absolute URLs.
     * e.g. http://localhost:8080
     */
    private String publicBaseUrl = "http://localhost:8080";

    public String getPublicBaseUrl() { return publicBaseUrl; }
    public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
}
