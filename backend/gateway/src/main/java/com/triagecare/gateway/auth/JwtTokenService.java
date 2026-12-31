package com.triagecare.gateway.auth;

import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey key;
    private final String issuer;
    private final Clock clock;

    JwtTokenService(
            @Value("${triagecare.security.jwt-secret}") String secret,
            @Value("${triagecare.security.jwt-issuer}") String issuer) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.issuer = issuer;
        this.clock = Clock.systemUTC();
    }

    public String createToken(AuthenticatedUser user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(user.username())
                .issuer(issuer)
                .claim("name", user.displayName())
                .claim("role", user.role())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(8 * 60 * 60)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
