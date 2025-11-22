package net.avery.averyblog.service;

import net.avery.averyblog.util.JsonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;

@Service
public class RedisService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    public void set(String key, String value, long timeout, TimeUnit unit) {
        stringRedisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    public String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }

    public <T> void setObject(String key, T object, long timeout, TimeUnit unit) {
        String json = JsonUtil.toJson(object);
        set(key, json, timeout, unit);
    }

    public <T> T getObject(String key, Class<T> clazz) {
        String json = get(key);
        if (json == null) {
            return null;
        }
        return JsonUtil.toObject(json, clazz);
    }


    public void setRefreshToken(String userId, String refreshToken, long expireSeconds) {
        set("auth:refresh:" + userId, refreshToken, expireSeconds, TimeUnit.SECONDS);
    }

    public String getRefreshToken(String userId) {
        return get("auth:refresh:" + userId);
    }

    public void addTokenBlacklist(String jti, long expireSeconds) {
        set("jwt:blacklist:" + jti, "1", expireSeconds, TimeUnit.SECONDS);
    }
    public boolean isTokenBlacklisted(String jti) {
        return get("jwt:blacklist:" + jti) != null;
    }

    // 用户缓存：可按 userId 维度缓存 JSON
    public void setUserCache(String userId, String userJson, long expireSeconds) {
        set("auth:user:" + userId, userJson, expireSeconds, TimeUnit.SECONDS);
    }
    public String getUserCache(String userId) {
        return get("auth:user:" + userId);
    }
}
