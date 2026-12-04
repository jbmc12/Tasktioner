package com.tasktioner.task.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;

/**
 * Security setup for a stateless REST API that uses signed tokens (JWT).
 *
 * <p>How a request is authenticated:</p>
 * <ol>
 *   <li>The client signs in with {@code POST /api/auth/login} and receives a token signed with HMAC-SHA256
 *       using the secret in {@code app.jwt.secret}.</li>
 *   <li>Every later request sends {@code Authorization: Bearer <token>}.</li>
 *   <li>Spring Security's resource-server filter checks the signature and the expiry with {@link #jwtDecoder}.
 *       A missing, forged or expired token gets {@code 401 Unauthorized} before reaching any controller.</li>
 *   <li>Controllers read the user's id from the token's subject (see {@code CurrentUser}).</li>
 * </ol>
 *
 * <p>No server-side session is kept, so the API can be restarted or scaled without signing anyone out
 * (until the token expires).</p>
 */
@Configuration
public class SecurityConfig {

    /** Created by Spring, which finds this class through {@code @Configuration} and calls its {@code @Bean} methods. */
    public SecurityConfig() {
    }

    /**
     * Which URLs are public and how the rest are protected.
     *
     * <ul>
     *   <li>CSRF protection is off: it guards cookie-based sessions, and this API uses no cookies.</li>
     *   <li>CORS uses {@link #corsConfigurationSource} so the Angular app on another port may call the API.</li>
     *   <li>{@code OPTIONS} (browser CORS pre-flight), register, login and Spring's {@code /error} page are public;
     *       everything else needs a valid token.</li>
     * </ul>
     *
     * @param http Spring Security's builder for the filter chain
     * @return the configured filter chain
     * @throws Exception if Spring Security cannot build the chain
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /**
     * Reads the token from the {@code Authorization} header, except on {@code /api/auth/**}.
     *
     * <p>By default Spring rejects a broken token even on public URLs. Ignoring the header on register and
     * login means an old token left in a client can never stop someone from signing in again.</p>
     *
     * @return the resolver used by the resource-server filter
     */
    @Bean
    BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
        return request -> request.getRequestURI().startsWith("/api/auth/") ? null : headerResolver.resolve(request);
    }

    /**
     * Hashes passwords with BCrypt (salted and deliberately slow), so the database never holds a password
     * that could be read back.
     *
     * @return the password encoder used to register and to check logins
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * The key that signs and verifies tokens, built from the Base64 text in {@code app.jwt.secret}.
     * HS256 needs at least 32 bytes.
     *
     * @param base64Secret value of {@code app.jwt.secret} (or the {@code JWT_SECRET} environment variable)
     * @return the HMAC-SHA256 key shared by {@link #jwtEncoder} and {@link #jwtDecoder}
     */
    @Bean
    SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String base64Secret) {
        return new SecretKeySpec(Base64.getDecoder().decode(base64Secret), "HmacSHA256");
    }

    /**
     * Creates signed tokens; used by {@code TokenService} at register and login.
     *
     * @param jwtSecretKey the shared signing key
     * @return an encoder that signs with HS256
     */
    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return NimbusJwtEncoder.withSecretKey(jwtSecretKey).algorithm(MacAlgorithm.HS256).build();
    }

    /**
     * Checks the signature and expiry of incoming tokens; used automatically by the resource-server filter.
     *
     * @param jwtSecretKey the shared signing key
     * @return a decoder that only accepts HS256 tokens signed with this key
     */
    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /**
     * Lets browsers call the API from the web app's address. Without it, a page served from
     * {@code localhost:4200} could not read responses from {@code localhost:8080}.
     * The Android app is not a browser and is not affected by CORS.
     *
     * @param allowedOrigins comma-separated list from {@code app.cors.allowed-origins}
     * @return the CORS rules for every {@code /api/**} URL
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
