package de.geckosoft.geckoshoppinglistserver.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void crateTokenContainsUserIdAndExpiresAfterOneHour(){
        SecretKey key = Jwts.SIG.HS256.key().build();
        JwtService jwtService = new JwtService(key);
        UUID userId = UUID.randomUUID();

        String token = jwtService.createToken(userId);
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals(userId.toString(), claims.getSubject());
        assertEquals(Duration.ofHours(1),
                Duration.between(
                        claims.getIssuedAt().toInstant(),
                        claims.getExpiration().toInstant()));
    }

    @Test
    void verifyTokenReturnsUserIdForValidToken() {
        SecretKey key = Jwts.SIG.HS256.key().build();
        JwtService service = new JwtService(key);
        UUID userId = UUID.randomUUID();

        assertEquals(userId, service.verifyToken(service.createToken(userId)));
    }

    @Test
    void verifyTokenRejectsTokenSignedWithAnotherKey() {
        SecretKey key = Jwts.SIG.HS256.key().build();
        SecretKey otherKey = Jwts.SIG.HS256.key().build();
        JwtService service = new JwtService(key);
        JwtService otherService = new JwtService(otherKey);

        String token = otherService.createToken(UUID.randomUUID());

        assertThrows(JwtException.class, () -> service.verifyToken(token));
    }

    @Test
    void verifyTokenRejectsExpiredToken() {
        SecretKey key = Jwts.SIG.HS256.key().build();
        JwtService service = new JwtService(key);

        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertThrows(ExpiredJwtException.class, () -> service.verifyToken(token));
    }
}