package net.avery.averyblog.config;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Component
public class RedisDebugConfig {
    private static final Logger log = LoggerFactory.getLogger(RedisDebugConfig.class);
    @Value("${spring.redis.host:#{null}}")
    private String host;
    @Value("${spring.redis.port:#{null}}")
    private Integer port;
    @PostConstruct
    public void init() {
        log.info("Resolved spring.redis.host = {}", host);
        log.info("Resolved spring.redis.port = {}", port);
    }
}

