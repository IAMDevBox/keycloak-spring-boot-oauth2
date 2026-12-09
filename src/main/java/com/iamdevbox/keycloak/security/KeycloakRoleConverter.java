package com.iamdevbox.keycloak.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Maps Keycloak roles to Spring Security authorities.
 *
 * Reads realm_access.roles and resource_access.{this client}.roles only.
 * Roles belonging to other clients are ignored on purpose: otherwise an
 * "admin" role on an unrelated client would grant ROLE_ADMIN here.
 */
@Component
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String clientId;

    public KeycloakRoleConverter(@Value("${app.client-id}") String clientId) {
        this.clientId = clientId;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        Object ownClient = resourceAccess == null ? null : resourceAccess.get(clientId);

        return Stream.concat(roles(jwt.getClaimAsMap("realm_access")), roles(ownClient))
            .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
            .distinct()
            .toList();
    }

    private static Stream<String> roles(Object access) {
        if (access instanceof Map<?, ?> map && map.get("roles") instanceof List<?> list) {
            return list.stream().map(String::valueOf);
        }
        return Stream.empty();
    }
}
