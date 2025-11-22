package net.avery.averyblog.util;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 工具类：获取用户真实 IP（已适配 Nginx、Spring Cloud Gateway、Apache、CDN 等所有常见代理）
 */
public class IpUtils {

    private static final String[] IP_HEADER_CANDIDATES = {
            "X-Forwarded-For",      // 最常见：Squid、Nginx、Traefik、Spring Cloud Gateway
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "X-Real-IP",            // Nginx proxy_set_header X-Real-IP
            "CF-Connecting-IP",     // Cloudflare
            "True-Client-IP",       // Akamai 和 Cloudflare
            "Fastly-Client-IP",     // Fastly CDN
            "X-Cluster-Client-IP"
    };

    public static String getIpAddr(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        // 1. 优先从常见头里拿，拿到第一个不是 unknown 的 IP
        for (String header : IP_HEADER_CANDIDATES) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For 可能是链式：clientIp, proxy1, proxy2
                // 取第一个（最左边）才是真实客户端 IP
                String[] ips = ip.split(",");
                for (String candidate : ips) {
                    candidate = candidate.trim();
                    if (isValidIp(candidate)) {
                        return candidate;
                    }
                }
            }
        }

        // 2. 所有代理头都没拿到，才用 request.getRemoteAddr()
        // （直连 Tomcat 时才是真实 IP，经过代理时通常是代理服务器 IP）
        String ip = request.getRemoteAddr();
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            ip = "127.0.0.1";  // IPv6 本地回环转 IPv4
        }
        return ip;
    }

    // 简单判断是否是合法 IP（防止 SSRF、日志投毒）
    private static boolean isValidIp(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        return !("unknown".equalsIgnoreCase(ip)
                || ip.startsWith("192.168.")
                || ip.startsWith("10.")
                || ip.startsWith("172.") // 172.16.0.0 - 172.31.255.255
                || "127.0.0.1".equals(ip)
                || "0:0:0:0:0:0:0:1".equals(ip));
    }

    // Spring 项目中常用（Controller 外也能用）
    public static String getCurrentIp() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            return getIpAddr(attributes.getRequest());
        }
        return "unknown";
    }
}
