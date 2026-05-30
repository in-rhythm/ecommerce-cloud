package com.ecommerce.product.service;

import com.ecommerce.product.entity.Product;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Slf4j
@Service
public class CacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final long CACHE_TTL_MINUTES = 30;
    private static final String PRODUCT_CACHE_PREFIX = "product:";
    private static final String LOCK_PREFIX = "lock:product:";

    public CacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 从缓存获取商品，缓存没有则查数据库
     */
    public Product getProductWithCache(Long productId, Supplier<Product> dbLoader) {
        String cacheKey = PRODUCT_CACHE_PREFIX + productId;

        // 1. 查缓存
        String cachedJson = redisTemplate.opsForValue().get(cacheKey);
        if (cachedJson != null) {
            log.debug("缓存命中: productId={}", productId);
            try {
                return objectMapper.readValue(cachedJson, Product.class);
            } catch (JsonProcessingException e) {
                log.error("缓存反序列化失败: {}", e.getMessage());
                // 反序列化失败就删掉坏缓存，重新查数据库
                redisTemplate.delete(cacheKey);
            }
        }

        // 2. 缓存未命中，加锁查数据库
        log.info("缓存未命中，查数据库: productId={}", productId);
        String lockKey = LOCK_PREFIX + productId;

        if (tryLock(lockKey)) {
            try {
                // 双重校验
                cachedJson = redisTemplate.opsForValue().get(cacheKey);
                if (cachedJson != null) {
                    try {
                        return objectMapper.readValue(cachedJson, Product.class);
                    } catch (JsonProcessingException e) {
                        redisTemplate.delete(cacheKey);
                    }
                }

                // 查数据库
                Product product = dbLoader.get();

                // 写缓存
                if (product != null) {
                    String json = objectMapper.writeValueAsString(product);
                    redisTemplate.opsForValue().set(cacheKey, json, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
                    log.info("写入缓存: productId={}", productId);
                }
                return product;
            } catch (JsonProcessingException e) {
                log.error("序列化失败: {}", e.getMessage());
                return dbLoader.get();
            } finally {
                unlock(lockKey);
            }
        } else {
            // 没拿到锁，等100ms重试
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return dbLoader.get();
        }
    }

    /**
     * 删除缓存
     */
    public void evictProductCache(Long productId) {
        String cacheKey = PRODUCT_CACHE_PREFIX + productId;
        redisTemplate.delete(cacheKey);
        log.info("删除缓存: productId={}", productId);
    }

    private boolean tryLock(String lockKey) {
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(success);
    }

    private void unlock(String lockKey) {
        redisTemplate.delete(lockKey);
    }
}