package com.rice.trade.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.trade.entity.ProductCategory;
import com.rice.trade.entity.ProductUnit;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class BaseDataCacheService {

    private static final Logger log = LoggerFactory.getLogger(BaseDataCacheService.class);
    private static final Duration TTL = Duration.ofDays(1);
    private static final String PRODUCT_CATEGORIES_KEY = "rice-trade:base-data:product-categories";
    private static final String PRODUCT_UNITS_KEY = "rice-trade:base-data:product-units";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public BaseDataCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void evictBaseDataOnStartup() {
        evictProductCategories();
        evictProductUnits();
    }

    public List<ProductCategory> productCategories(Supplier<List<ProductCategory>> loader) {
        return list(PRODUCT_CATEGORIES_KEY, ProductCategory.class, loader);
    }

    public void evictProductCategories() {
        delete(PRODUCT_CATEGORIES_KEY);
    }

    public void storeProductCategories(List<ProductCategory> categories) {
        write(PRODUCT_CATEGORIES_KEY, categories);
    }

    public List<ProductUnit> productUnits(Supplier<List<ProductUnit>> loader) {
        return list(PRODUCT_UNITS_KEY, ProductUnit.class, loader);
    }

    public void evictProductUnits() {
        delete(PRODUCT_UNITS_KEY);
    }

    public void storeProductUnits(List<ProductUnit> units) {
        write(PRODUCT_UNITS_KEY, units);
    }

    private <T> List<T> list(String key, Class<T> itemClass, Supplier<List<T>> loader) {
        Optional<List<T>> cached = read(key, itemClass);
        if (cached.isPresent()) {
            return cached.get();
        }
        try {
            List<T> loaded = loader.get();
            write(key, loaded);
            return loaded;
        } catch (RuntimeException ex) {
            delete(key);
            throw ex;
        }
    }

    private <T> Optional<List<T>> read(String key, Class<T> itemClass) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readerForListOf(itemClass).readValue(json));
        } catch (IOException | RuntimeException ex) {
            log.warn("Read base data cache failed: {}", key, ex);
            delete(key);
            return Optional.empty();
        }
    }

    private void write(String key, List<?> values) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(values), TTL);
        } catch (IOException | RuntimeException ex) {
            log.warn("Write base data cache failed: {}", key, ex);
        }
    }

    private void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Delete base data cache failed: {}", key, ex);
        }
    }
}
