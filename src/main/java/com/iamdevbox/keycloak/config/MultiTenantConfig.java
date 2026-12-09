package com.iamdevbox.keycloak.config;

import com.iamdevbox.keycloak.security.KeycloakRoleConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Multi-realm variant, enabled with the "multitenant" profile.
 * Only issuers listed in app.trusted-issuers are accepted.
 */
@Configuration
@Profile("multitenant")
public class MultiTenantConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain multiTenantFilterChain(
            HttpSecurity http,
            KeycloakRoleConverter roleConverter,
            @Value("${app.trusted-issuers}") List<String> trustedIssuers) throws Exception {

        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(roleConverter);
        Map<String, AuthenticationManager> managers = new ConcurrentHashMap<>();

        // Returning null rejects the token before any request is made to its issuer
        AuthenticationManagerResolver<String> byIssuer = issuer -> !trustedIssuers.contains(issuer) ? null
            : managers.computeIfAbsent(issuer, iss -> {
                JwtAuthenticationProvider provider =
                    new JwtAuthenticationProvider(JwtDecoders.fromIssuerLocation(iss));
                provider.setJwtAuthenticationConverter(jwtConverter);
                return provider::authenticate;
            });

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .authenticationManagerResolver(new JwtIssuerAuthenticationManagerResolver(byIssuer))
            );

        return http.build();
    }
}
