package net.avery.averyblog.util;

import io.jsonwebtoken.*;
import lombok.Getter;
import net.avery.averyblog.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class JwtUtil {
    // 密钥
    @Value("${jwt.secret-key}")
    private String secretKey;

    // 通行证过期时间（秒）
    @Getter
    @Value("${jwt.access-token-expire}")
    private Long accessTokenExpire;

    // 刷新令牌过期时间（秒）
    @Value("${jwt.refresh-token-expire}")
    private Long refreshTokenExpire;

    // 签发人
    @Value("${jwt.issuer}")
    private String issuer;

    public String generateAccessToken(CustomUserDetails user) {
        Integer userId = user.getUserId();
        return Jwts.builder()
                .setHeaderParam("typ", "JWT")
                .setHeaderParam("alg", "HS256")
                .setId(UUID.randomUUID().toString())
                .setIssuer(issuer)
                .setIssuedAt(new Date())
                .setSubject(String.valueOf(userId))
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpire * 1000))
                .claim("roles", user.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toList()))
                .claim("username", user.getUsername()) // A：增加用户名到 claims 中
                .signWith(SignatureAlgorithm.HS256, secretKey)
                .compact();
    }

    public String generateRefreshToken(CustomUserDetails user) {
        Integer userId = user.getUserId();
        return Jwts.builder()
                .setHeaderParam("typ", "JWT")
                .setHeaderParam("alg", "HS256")
                .setId(UUID.randomUUID().toString())
                .setIssuer(issuer)
                .setIssuedAt(new Date())
                .setSubject(userId.toString())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpire * 1000))
                .claim("username", user.getUsername()) // A：增加用户名到 claims 中
                .signWith(SignatureAlgorithm.HS256, secretKey)
                .compact();
    }

    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser().setSigningKey(secretKey).parseClaimsJws(token).getBody();
    }

    public Integer getUserId(String token) {
        try {
            return Integer.valueOf(parseToken(token).getSubject());
        } catch (Exception e) {
            return null;
        }
    }

    public String getJti(String token) {
        try {
            return parseToken(token).getId();
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isExpired(String token) {
        try {
            Date exp = parseToken(token).getExpiration();
            return exp.before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    public String getUsername(String token) {
        try {
            return parseToken(token).get("username", String.class);
        } catch (Exception e) {
            return null;
        }
    }

    public long getRefreshTokenExpire() {
        return refreshTokenExpire;
    }
}

