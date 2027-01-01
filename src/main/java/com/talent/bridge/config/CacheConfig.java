package com.talent.bridge.config;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;
import java.util.List;

// order = 0 puts the cache check outside the transaction, so a cached answer never takes a database connection.
@Configuration
@EnableCaching(order = 0)
public class CacheConfig implements CachingConfigurer {

    public static final String DASHBOARD = "dashboard";

    // The longest an out-of-date figure can last if clearing the cache is missed.
    static final Duration DASHBOARD_TTL = Duration.ofSeconds(60);

    @Bean
    RedisCacheManagerBuilderCustomizer dashboardCache() {
        return builder -> builder.withCacheConfiguration(DASHBOARD, RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(DASHBOARD_TTL)
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(List.class))));
    }

    // If Redis is down, log it and use the database instead of failing the dashboard or an import.
    @Override
    public CacheErrorHandler errorHandler() { return new LoggingCacheErrorHandler(); }
}
