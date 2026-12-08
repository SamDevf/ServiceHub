package com.servicehub.api.v1;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenErrors;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
class MarketplaceSecurity {

    @Bean
    @Order(1)
    SecurityFilterChain marketplaceChain(HttpSecurity http, MarketplaceTokens tokens, MarketplaceStore store,
            ObjectMapper mapper, @Value("${servicehub.cors.allowed-origins}") String origins) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Request-Id"));
        cors.setExposedHeaders(List.of("Location", "X-Request-Id"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", cors);

        AuthenticationEntryPoint unauthorized = (request, response, failure) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            MarketplaceProblems.write(request, response, mapper, HttpStatus.UNAUTHORIZED,
                    "unauthorized", "Um token de acesso válido é necessário.");
        };

        return http.securityMatcher("/api/v1/**")
                .cors(config -> config.configurationSource(source))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler((request, response, failure) -> MarketplaceProblems.write(
                                request, response, mapper, HttpStatus.FORBIDDEN, "forbidden",
                                "Você não tem permissão para esta operação.")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/info", "/api/v1/services/**", "/api/v1/reviews/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/services").hasRole("PROVIDER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/service-requests").hasAnyRole("CLIENT", "PROVIDER")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.authenticationEntryPoint(unauthorized)
                        .jwt(jwt -> jwt.decoder(tokens.decoder()).jwtAuthenticationConverter(token -> {
                            var account = store.credentials(token.getSubject())
                                    .filter(user -> user.active() && token.getClaim("uid") instanceof Number id
                                            && id.longValue() == user.id())
                                    .orElseThrow(() -> new OAuth2AuthenticationException(
                                            BearerTokenErrors.invalidToken("Conta inválida ou inativa.")));
                            var actor = new MarketplaceDtos.Actor(account.id(), account.role());
                            return UsernamePasswordAuthenticationToken.authenticated(actor, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + account.role().name())));
                        })))
                .build();
    }
}
