package com.forms.resolver.db;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot application for DB Resolver Service
 * Generic microservice to resolve fields from any database
 */
@SpringBootApplication
public class DbResolverApplication {

    public static void main(String[] args) {
        SpringApplication.run(DbResolverApplication.class, args);
    }
}
