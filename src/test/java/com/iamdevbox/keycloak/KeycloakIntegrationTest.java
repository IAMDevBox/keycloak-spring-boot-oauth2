package com.iamdevbox.keycloak;

import dasniko.testcontainers.keycloak.KeycloakContainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end: real Keycloak, real tokens, the same realm file Docker Compose imports. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class KeycloakIntegrationTest {

    @Container
    static KeycloakContainer keycloak = new KeycloakContainer("quay.io/keycloak/keycloak:26.8.2")
        .withCopyFileToContainer(MountableFile.forHostPath("docker/realm-export.json"),
            "/opt/keycloak/data/import/demo-realm.json");

    @DynamicPropertySource
    static void issuer(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
            () -> keycloak.getAuthServerUrl() + "/realms/demo");
    }

    @Autowired
    MockMvc mockMvc;

    @Test
    void userTokenCanReadProfileButNotAdmin() throws Exception {
        String bearer = "Bearer " + token("testuser");
        mockMvc.perform(get("/api/profile").header("Authorization", bearer)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer)).andExpect(status().isForbidden());
    }

    @Test
    void adminTokenCanReadAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token("adminuser")))
            .andExpect(status().isOk());
    }

    private String token(String username) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "password"); // test shortcut only, removed in OAuth 2.1
        form.add("client_id", "demo-app");
        form.add("client_secret", "demo-secret");
        form.add("username", username);
        form.add("password", "password");

        Map<?, ?> response = RestClient.create().post()
            .uri(keycloak.getAuthServerUrl() + "/realms/demo/protocol/openid-connect/token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(Map.class);
        return (String) response.get("access_token");
    }
}
