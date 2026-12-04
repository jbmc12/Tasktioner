package com.tasktioner.task.auth;

import com.tasktioner.task.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Creates the signed token (JWT) that proves who the user is.
 *
 * <p>A JWT is three Base64 parts separated by dots: a header (algorithm), the claims (who and until when) and a
 * signature over both. The claims written here are:</p>
 * <ul>
 *   <li>{@code iss} "tasktioner": who issued it;</li>
 *   <li>{@code sub}: the user's id, read back by {@link CurrentUser};</li>
 *   <li>{@code username}: for convenience, not used for security decisions;</li>
 *   <li>{@code iat} / {@code exp}: issued-at and expiry ({@code app.jwt.expiration-hours}, 8 hours by default).</li>
 * </ul>
 * <p>The claims are readable by anyone, so nothing secret (like the password) goes in them.</p>
 */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final Duration lifetime;

    /**
     * Created by Spring.
     *
     * @param jwtEncoder      signer configured in {@code SecurityConfig}
     * @param expirationHours how long a token stays valid, from {@code app.jwt.expiration-hours}
     */
    public TokenService(JwtEncoder jwtEncoder, @Value("${app.jwt.expiration-hours}") long expirationHours) {
        this.jwtEncoder = jwtEncoder;
        this.lifetime = Duration.ofHours(expirationHours);
    }

    /**
     * Issues a new token for a user who just registered or signed in.
     *
     * @param user the authenticated user
     * @return the token text and the moment it expires
     */
    public IssuedToken issueFor(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(lifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("tasktioner")
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    /**
     * A freshly issued token.
     *
     * @param value     the encoded JWT, sent by clients as {@code Authorization: Bearer <value>}
     * @param expiresAt when it stops being accepted; the clients use it to sign out on time
     */
    public record IssuedToken(String value, Instant expiresAt) {
    }
}
