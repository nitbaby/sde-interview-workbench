package dev.tripdesk.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Day 11: stateless OAuth2 resource server. Active only with --spring.profiles.active=secure.
 *
 * Token validation:
 *  - tripdesk.security.jwt-mode=hmac (default here): HS256 with a DEMO shared secret, so you can mint tokens
 *    with scripts/mint-token.sh and no IdP is needed.
 *  - tripdesk.security.jwt-mode=idp: set spring.security.oauth2.resourceserver.jwt.issuer-uri (Keycloak/Auth0/Cognito)
 *    and Spring Boot builds the decoder for you (signature, iss, exp validated against the IdP's JWKS).
 */
@Configuration
@Profile("secure")
@EnableMethodSecurity
public class JwtSecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable) // stateless bearer API, no cookies
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/stub/**").permitAll() // internal flaky pricing stub (demo)
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAuthority("SCOPE_trips.read")
                        .requestMatchers("/api/**").hasAuthority("SCOPE_trips.write") // DELETE additionally needs ROLE_ADMIN (@PreAuthorize)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtConverter())))
                .build();
    }

    /** scope/scp claim -> SCOPE_x authorities; `roles` claim -> ROLE_X authorities. */
    @Bean
    JwtAuthenticationConverter jwtConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter conv = new JwtAuthenticationConverter();
        conv.setJwtGrantedAuthoritiesConverter((Jwt jwt) -> {
            Collection<GrantedAuthority> out = new ArrayList<>(scopes.convert(jwt));
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles != null) roles.forEach(r -> out.add(new SimpleGrantedAuthority("ROLE_" + r)));
            return out;
        });
        return conv;
    }

    @Bean
    @ConditionalOnProperty(name = "tripdesk.security.jwt-mode", havingValue = "hmac", matchIfMissing = true)
    JwtDecoder hmacDecoder(@Value("${tripdesk.security.demo-hmac-secret}") String secret) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefault()); // exp / nbf
        return decoder;
    }
}
