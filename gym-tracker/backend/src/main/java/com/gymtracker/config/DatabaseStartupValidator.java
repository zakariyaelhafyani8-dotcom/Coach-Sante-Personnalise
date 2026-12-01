package com.gymtracker.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class DatabaseStartupValidator {

    @Value("${spring.datasource.url}")
    private String url;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @PostConstruct
    void validate() {
        if (url == null || !url.startsWith("jdbc:postgresql:")) {
            throw new IllegalStateException("spring.datasource.url must be a PostgreSQL JDBC URL");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("SPRING_DATASOURCE_USERNAME must be provided");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("SPRING_DATASOURCE_PASSWORD must be provided");
        }
    }
}
