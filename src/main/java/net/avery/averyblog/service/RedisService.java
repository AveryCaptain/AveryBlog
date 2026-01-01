package net.avery.averyblog.service;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import net.avery.averyblog.entity.Comment;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.util.JsonUtil;
import net.avery.averyblog.vo.TagsVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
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
    public void setUserCache(String userId, String userJson, long expireSeconds) {
        set("auth:user:" + userId, userJson, expireSeconds, TimeUnit.SECONDS);
    }
    public String getUserCache(String userId) {
        return get("auth:user:" + userId);
    }
    public Map<Integer, String> getUserCacheBatch(Set<Integer> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        Map<Integer, String> idToKeyMap = userIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> "auth:user:" + id
                ));
        List<String> keys = new ArrayList<>(idToKeyMap.values());
        List<String> values = stringRedisTemplate.opsForValue().multiGet(keys);
        Map<Integer, String> result = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            assert values != null;
            String value = values.get(i);
            if (value != null) {
                Integer userId = Integer.valueOf(keys.get(i).substring("auth:user:".length()));
                result.put(userId, value);
            }
        }
        return result;
    }
    public Map<Integer, String> getAvatarCacheBatch(Set<Integer> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        Map<Integer, String> idToKeyMap = userIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> "auth:avatar:" + id
                ));
        List<String> keys = new ArrayList<>(idToKeyMap.values());
        List<String> values = stringRedisTemplate.opsForValue().multiGet(keys);
        Map<Integer, String> result = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            assert values != null;
            String value = values.get(i);
            if (value != null) {
                Integer userId = Integer.valueOf(keys.get(i).substring("auth:avatar:".length()));
                result.put(userId, value);
            }
        }
        return result;
    }
    public Map<Integer, String> getCategoryCacheBatch(Set<Integer> categoryIds) {
        if(CollectionUtils.isEmpty(categoryIds)){
            return Collections.emptyMap();
        }
        Map<Integer, String> idToKeyMap = categoryIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> "article:category:" + id
                ));
        List<String> keys = new ArrayList<>(idToKeyMap.values());
        List<String> values = stringRedisTemplate.opsForValue().multiGet(keys);
        Map<Integer, String> result = new HashMap<>();
        for(int i = 0; i < keys.size(); i++) {
            assert values != null;
            String value = values.get(i);
            if(value != null){
                Integer categoryId = Integer.valueOf(keys.get(i).substring("article:category:".length()));
                result.put(categoryId, value);
            }
        }
        return result;
    }
    public void setUserCacheBatch(Map<Integer, String> map) {
        if (CollectionUtils.isEmpty(map)) {
            return;
        }
        stringRedisTemplate.executePipelined((RedisConnection connection) -> {
            map.forEach((userId, username) -> {
                String key = "auth:user:" + userId;
                String value = StringUtils.hasText(username) ? username : "";
                connection.stringCommands().set(
                        key.getBytes(StandardCharsets.UTF_8),
                        value.getBytes(StandardCharsets.UTF_8)
                );
                connection.keyCommands().expire(
                        key.getBytes(StandardCharsets.UTF_8),
                        24 * 60 * 60L
                );
            });
            return null;
        });
    }
    public void setAvatarCacheBatch(Map<Integer, String> map) {
        if (CollectionUtils.isEmpty(map)) {
            return;
        }
        stringRedisTemplate.executePipelined((RedisConnection connection) -> {
            map.forEach((userId, avatar) -> {
                String key = "auth:avatar:" + userId;
                String value = StringUtils.hasText(avatar) ? avatar : "";
                connection.stringCommands().set(
                        key.getBytes(StandardCharsets.UTF_8),
                        value.getBytes(StandardCharsets.UTF_8)
                );
                connection.keyCommands().expire(
                        key.getBytes(StandardCharsets.UTF_8),
                        24 * 60 * 60L
                );
            });
            return null;
        });
    }
    public void setCategoryCacheBatch(Map<Integer, String> map) {
        if(CollectionUtils.isEmpty(map)){
            return;
        }
        stringRedisTemplate.executePipelined((RedisConnection connection) -> {
            map.forEach((categoryId, categoryName) -> {
                String key = "article:category:" + categoryId;
                String value = StringUtils.hasText(categoryName) ? categoryName : "";
                connection.stringCommands().set(
                        key.getBytes(StandardCharsets.UTF_8),
                        value.getBytes(StandardCharsets.UTF_8)
                );
                connection.keyCommands().expire(
                        key.getBytes(StandardCharsets.UTF_8),
                        24 * 60 * 60L
                );
            });
            return null;
        });
    }
    public List<TagsVO> getArticleTagsCache(Integer articleId) {
        if (articleId == null) return Collections.emptyList();
        String key = "article:tags:" + articleId;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(json) || "[]".equals(json)) {
            return Collections.emptyList();
        }
        try {
            return JsonUtil.toObject(json, new TypeReference<List<TagsVO>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
    public Map<Integer, List<TagsVO>> getArticleTagsCacheBatch(Set<Integer> articleIds) {
        if (CollectionUtils.isEmpty(articleIds)) {
            return Collections.emptyMap();
        }
        List<String> keys = articleIds.stream()
                .map(id -> "article:tags:" + id)
                .toList();
        List<String> values = stringRedisTemplate.opsForValue().multiGet(keys);
        Map<Integer, List<TagsVO>> result = new HashMap<>();
        Iterator<Integer> idIterator = articleIds.iterator();
        for (int i = 0; i < keys.size() && idIterator.hasNext(); i++) {
            Integer articleId = idIterator.next();
            String json = (values != null && i < values.size()) ? values.get(i) : null;
            if (StringUtils.hasText(json) && !"[]".equals(json)) {
                result.put(articleId, JsonUtil.toObject(json, new TypeReference<List<TagsVO>>() {}));
            } else {
                result.put(articleId, Collections.emptyList());
            }
        }
        return result;
    }
    public void setArticleTagsCache(Integer articleId, List<TagsVO> tags) {
        if (articleId == null) return;
        String key = "article:tags:" + articleId;
        String json = CollectionUtils.isEmpty(tags)
                ? "[]"
                : JsonUtil.toJson(tags);
        stringRedisTemplate.opsForValue().set(key, json, 24, TimeUnit.HOURS);
    }
    public void deleteByPattern(String pattern) {
        if (!StringUtils.hasText(pattern)) return;
        Set<String> keys = stringRedisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }
}
