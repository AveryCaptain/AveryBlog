package net.avery.averyblog.security;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
@Component
public class JwtAuthonticationFilter extends OncePerRequestFilter {
    private static final Logger logger = LoggerFactory.getLogger(JwtAuthonticationFilter.class);
    @Autowired
    private RedisService redisService;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private CustomUserDetailsService userDetailsService;
    private static final String[] PUBLIC_PATH_PREFIXES = new String[]{
            "/api/v1/auth/refresh",
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/getCaptcha",
            "/api/v1/auth/captcha",
            "/api/v1/auth/logout",
            "/api/v1/admin/login"
    };
    private boolean isPublicPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        for (String p : PUBLIC_PATH_PREFIXES) {
            if (path.startsWith(p)) return true;
        }
        return false;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authHeader.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        } catch (ExpiredJwtException e) {
            logger.info("JWT 已过�? {}", e.getMessage());
            e.printStackTrace();
            if (isPublicPath(request)) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"token已过期\",\"data\":null}");
            return;
        } catch (JwtException e) {
            logger.debug("JWT 无效: {}", e.getMessage());
            e.printStackTrace();
            if (isPublicPath(request)) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"token无效\",\"data\":null}");
            return;
        } catch (Exception ex) {
            logger.debug("解析 token 时发生未知错误：{}", ex.getMessage());
            ex.printStackTrace();
            filterChain.doFilter(request, response);
            return;
        }
        String username = null;
        Integer userId = null;
        if (claims.get("username") != null) {
            username = claims.get("username", String.class);
        }
        if (claims.get("userId") != null) {
            try {
                Object uidObj = claims.get("userId");
                if (uidObj instanceof Integer) {
                    userId = (Integer) uidObj;
                } else if (uidObj instanceof Number) {
                    userId = ((Number) uidObj).intValue();
                } else if (uidObj instanceof String) {
                    userId = Integer.valueOf((String) uidObj);
                }
            } catch (Exception ex) {
                logger.debug("无法�?claim.userId 解析为整�? {}", ex.getMessage());
            }
        }
        if (claims.getSubject() != null) {
            String sub = claims.getSubject();
            if (userId == null) {
                try {
                    userId = Integer.valueOf(sub);
                } catch (NumberFormatException ex) {
                    if (username == null) {
                        username = sub;
                    }
                    logger.trace("claim.sub 不是数字，作�?username 使用: {}", sub);
                }
            }
        }
        String jti = claims.getId();
        if ((username != null || userId != null)) {
            boolean blacklisted = false;
            try {
                blacklisted = (jti != null && redisService.isTokenBlacklisted(jti));
            } catch (Exception ex) {
                logger.warn("检�?token 黑名单时 Redis 操作失败：{}", ex.getMessage());
            }
            if (!blacklisted) {
                UserDetails userDetails = null;
                try {
                    if (username != null) {
                        try {
                            userDetails = userDetailsService.loadUserByUsername(username);
                        } catch (Exception ex) {
                            if (userId != null) {
                                logger.warn("使用username查询用户失败，尝试使用userId查询：{}", ex.getMessage());
                                userDetails = userDetailsService.loadUserById(userId);
                            } else {
                                throw ex;
                            }
                        }
                    } else if (userId != null) {
                        userDetails = userDetailsService.loadUserById(userId);
                    }
                } catch (Exception ex) {
                    logger.warn("根据 token 构建 UserDetails 失败：{}", ex.getMessage());
                }
                if (userDetails != null) {
                    UsernamePasswordAuthenticationToken authenticationToken =
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                    logger.debug("已为请求设置认证主体，principal={}，authorities={}", userDetails.getUsername(), userDetails.getAuthorities());
                } else {
                    logger.debug("无法根据 token 找到用户信息（username={}, userId={}", username, userId);
                }
            } else {
                logger.info("Token 已在黑名单中（jti={}），拒绝认证", jti);
            }
        } else {
            logger.debug("JWT 中没�?username �?userId，跳过认证。claims.subject={}, claims.id={}", claims.getSubject(), claims.getId());
        }
        filterChain.doFilter(request, response);
    }
}

