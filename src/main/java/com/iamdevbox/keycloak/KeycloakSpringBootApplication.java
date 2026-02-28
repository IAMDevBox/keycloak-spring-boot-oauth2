package com.iamdevbox.keycloak;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Keycloak Spring Boot OAuth2 Resource Server Demo
 *
 * Full tutorial: https://www.iamdevbox.com/posts/keycloak-spring-boot-oauth2-integration-complete-guide/
 */
@SpringBootApplication
public class KeycloakSpringBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(KeycloakSpringBootApplication.class, args);
    }
}
