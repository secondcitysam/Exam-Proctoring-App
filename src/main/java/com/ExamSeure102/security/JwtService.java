package com.ExamSeure102.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class JwtService {

    private final Key key;
    private final long ttlMillis;
    private final long leewayMillis;

    public JwtService(
            @Value("${jwt.secret:dev-secret-change-me-please-and-keep-stable}") String secret,
            @Value("${jwt.ttl-minutes:720}") long ttlMinutes,            // 12h default
            @Value("${jwt.leeway-seconds:60}") long leewaySeconds        // 60s clock skew
    ) {
        // allow raw text or base64
        byte[] bytes;
        try { bytes = Decoders.BASE64.decode(secret); } catch (Exception ignore) { bytes = secret.getBytes(); }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttlMillis = Duration.ofMinutes(ttlMinutes).toMillis();
        this.leewayMillis = Duration.ofSeconds(leewaySeconds).toMillis();
    }

    public String generate(String username, List<String> roles, Map<String, Object> extra) {
        long now = System.currentTimeMillis();
        JwtBuilder b = Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + ttlMillis))
                .claim("roles", roles)              // keep roles simple (e.g. ["ROLE_STUDENT"])
                .addClaims(extra == null ? Map.of() : extra)
                .signWith(key, SignatureAlgorithm.HS256);
        return b.compact();
    }

    public String generate(String username, List<String> roles) {
        return generate(username, roles, Map.of());
    }

    public String subject(String token) {
        return parseClaims(token).getSubject();
    }

    public List<String> roles(String token) {
        var c = parseClaims(token);
        Object r = c.get("roles");
        if (r instanceof List<?> l) {
            return l.stream().map(Object::toString).toList();
        }
        return List.of();
    }

    private Claims parseClaims(String token) {
        long now = System.currentTimeMillis();
        JwtParser parser = Jwts.parserBuilder()
                .setAllowedClockSkewSeconds(Math.max(0, leewayMillis/1000))
                .setSigningKey(key)
                .build();
        Claims c = parser.parseClaimsJws(token).getBody();
        Date exp = c.getExpiration();
        if (exp == null || exp.getTime() < (now - leewayMillis)) {
            throw new JwtException("Token expired");
        }
        return c;
    }
}
