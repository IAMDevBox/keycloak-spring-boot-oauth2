package com.iamdevbox.keycloak;

import com.iamdevbox.keycloak.config.SecurityConfig;
import com.iamdevbox.keycloak.controller.UserController;
import com.iamdevbox.keycloak.security.KeycloakRoleConverter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests using Spring Security's JWT mock — no Keycloak instance required.
 *
 * These tests verify that:
 * 1. Role-based access control works correctly
 * 2. JWT claims are properly extracted and returned
 * 3. Unauthorized requests are rejected
 */
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, KeycloakRoleConverter.class})
@Tag("unit")
class UserControllerUnitTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void profileEndpoint_WithUserRole_Returns200() throws Exception {
        mockMvc.perform(get("/api/profile")
                .with(jwt()
                    .jwt(jwt -> jwt
                        .claim("preferred_username", "john.doe")
                        .claim("email", "john@example.com")
                        .claim("realm_access", Map.of("roles", List.of("USER")))
                    )
                    .authorities(new KeycloakRoleConverter("demo-app"))
                ))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("john.doe"));
    }

    @Test
    void profileEndpoint_WithoutToken_Returns401() throws Exception {
        mockMvc.perform(get("/api/profile"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoint_WithUserRole_Returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .with(jwt()
                    .jwt(jwt -> jwt
                        .claim("preferred_username", "regular.user")
                        .claim("realm_access", Map.of("roles", List.of("USER")))
                    )
                    .authorities(new KeycloakRoleConverter("demo-app"))
                ))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpoint_WithAdminRole_Returns200() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .with(jwt()
                    .jwt(jwt -> jwt
                        .claim("preferred_username", "admin.user")
                        .claim("realm_access", Map.of("roles", List.of("USER", "ADMIN")))
                    )
                    .authorities(new KeycloakRoleConverter("demo-app"))
                ))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.adminUser").value("admin.user"));
    }

    @Test
    void publicHealth_WithoutToken_Returns200() throws Exception {
        mockMvc.perform(get("/api/public/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void adminRoleOnAnotherClient_Returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .with(jwt()
                    .jwt(jwt -> jwt
                        .claim("resource_access", Map.of("other-app", Map.of("roles", List.of("ADMIN"))))
                    )
                    .authorities(new KeycloakRoleConverter("demo-app"))
                ))
            .andExpect(status().isForbidden());
    }
}
