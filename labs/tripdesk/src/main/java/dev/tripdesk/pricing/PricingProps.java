package dev.tripdesk.pricing;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tripdesk.pricing")
public record PricingProps(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {}
