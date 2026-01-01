package net.avery.averyblog.util;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import net.avery.averyblog.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
@Component
public class JwtUtil {
    @Value("${jwt.secret-key}")
    private String secretKey;
    private SecretKey signingKey;
    @PostConstruct
    public void init() {
        if (secretKey.length() < 32) {
            signingKey = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        } else {
            signingKey = Keys.hmacShaKeyFor(secretKey.getBytes());
        }
    }
    @Getter
    @Value("${jwt.access-token-expire}")
    private Long accessTokenExpire;
    @Value("${jwt.refresh-token-expire}")
    private Long refreshTokenExpire;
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
                .claim("username", user.getUsername()) // 增加用户名到 claims �?
                .signWith(signingKey)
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
                .claim("username", user.getUsername())
                .signWith(signingKey)
                .compact();
    }
    public Claims parseToken(String token) throws JwtException {
        long allowedSkewSeconds = 60L;
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .setAllowedClockSkewSeconds(allowedSkewSeconds)
                .build()
                .parseClaimsJws(token)
                .getBody();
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

