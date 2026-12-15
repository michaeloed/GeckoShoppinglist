package de.geckosoft.geckoshoppinglistserver.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@RequiredArgsConstructor
public class JwtService {
    private final SecretKey signingKey;

    public String createToken(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(1, ChronoUnit.HOURS)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public UUID verifyToken(String token){
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .sig().clear().add(Jwts.SIG.HS256).and()
                .zip().clear().and()
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if(claims.getExpiration() == null) {
            throw new JwtException("Token does not have an expiration");
        }
        String subject = claims.getSubject();
        if (subject == null) {
            throw new JwtException("Token does not have a subject");
        }
        return UUID.fromString(subject);
    }
}
