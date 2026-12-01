package com.asc.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireHours;

    public JwtUtil(@Value("${asc.jwt.secret}") String secret,
                   @Value("${asc.jwt.expire-hours:12}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireHours = expireHours;
    }

    public String create(LoginUser user) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expireHours * 3600_000L);
        return Jwts.builder()
                .setSubject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("realName", user.getRealName())
                .claim("schoolId", user.getSchoolId() == null ? "" : String.valueOf(user.getSchoolId()))
                .claim("dataScope", user.getDataScope() == null ? 1 : user.getDataScope())
                .claim("roles", String.join(",", user.getRoleCodes()))
                .claim("perms", String.join(",", user.getPerms()))
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public LoginUser parse(String token) {
        Claims c = Jwts.parserBuilder().setSigningKey(key).build()
                .parseClaimsJws(token).getBody();
        LoginUser user = new LoginUser();
        user.setId(Long.valueOf(c.getSubject()));
        user.setUsername(c.get("username", String.class));
        user.setRealName(c.get("realName", String.class));
        String schoolId = c.get("schoolId", String.class);
        if (schoolId != null && !schoolId.isEmpty()) {
            user.setSchoolId(Long.valueOf(schoolId));
        }
        user.setDataScope(c.get("dataScope", Integer.class));
        user.setRoleCodes(split(c.get("roles", String.class)));
        user.setPerms(split(c.get("perms", String.class)));
        return user;
    }

    private List<String> split(String value) {
        if (value == null || value.isEmpty()) {
            return List.of();
        }
        return Arrays.asList(value.split(","));
    }
}
