package com.iamdevbox.keycloak;

import com.iamdevbox.keycloak.config.MultiTenantConfig;
import com.iamdevbox.keycloak.config.SecurityConfig;
import com.iamdevbox.keycloak.controller.UserController;
import com.iamdevbox.keycloak.security.KeycloakRoleConverter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, MultiTenantConfig.class, KeycloakRoleConverter.class})
@ActiveProfiles("multitenant")
@Tag("unit")
class MultiTenantSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void tokenFromUnlistedRealm_Returns401() throws Exception {
        String token = part("{\"alg\":\"RS256\"}")
            + "." + part("{\"iss\":\"http://localhost:8080/realms/master\"}")
            + "." + part("signature");

        mockMvc.perform(get("/api/profile").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    private static String part(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
