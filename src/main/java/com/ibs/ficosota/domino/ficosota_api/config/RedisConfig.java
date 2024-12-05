package com.ibs.ficosota.domino.ficosota_api.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettucePoolingClientConfiguration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.*;

import java.time.Duration;

/**
 * Configuration class for Redis caching.
 * Provides beans and settings for Redis connection, serialization, and cache management.
 * Extends CachingConfigurerSupport to override default cache configurations.
 */
@Slf4j
@Configuration
@EnableCaching
public class RedisConfig extends CachingConfigurerSupport {

    @Value("${spring.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.redis.port:6379}")
    private int redisPort;

    @Value("${spring.redis.timeout:2000}")
    private int timeout;

    @Value("${spring.cache.redis.time-to-live:3600s}")
    private Duration timeToLive;

    /**
     * Creates and configures the Redis connection factory using Lettuce driver.
     * Lettuce is a non-blocking Redis client that supports thread-safe synchronous,
     * asynchronous, and reactive usage patterns.
     *
     * @return configured LettuceConnectionFactory for Redis connections
     */
    @Bean
    public LettuceConnectionFactory redisConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(redisHost, redisPort);

        // Configure additional connection settings if needed
        // config.setPassword("your-password"); // If Redis requires authentication


        // Configure connection pooling
        LettucePoolingClientConfiguration clientConfig = LettucePoolingClientConfiguration.builder()
                .commandTimeout(Duration.ofSeconds(2))
                .poolConfig(new GenericObjectPoolConfig<>())
                .build();

        return new LettuceConnectionFactory(config, clientConfig);
    }

    /**
     * Creates a StringRedisTemplate for performing operations with Redis.
     * This template is specifically configured for String key-value operations,
     * which matches our needs for storing JSON-serialized documents.
     *
     * @param connectionFactory the Redis connection factory to use
     * @return configured StringRedisTemplate for Redis operations
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(LettuceConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        ObjectMapper mapper = JsonMapper.builder()
                .activateDefaultTyping(
                        LaissezFaireSubTypeValidator.instance,
                        ObjectMapper.DefaultTyping.NON_FINAL,
                        JsonTypeInfo.As.PROPERTY
                )
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)
                .addModule(new JavaTimeModule())
                .build();

        // Use Jackson2JsonRedisSerializer to handle serialization and deserialization
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(mapper, Object.class);

        // Set the serializers for both key and value
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.afterPropertiesSet();

        return template;
    }


    /**
     * Configures ObjectMapper for JSON serialization/deserialization.
     * Adds support for Java 8 date/time types (LocalDate, LocalDateTime, etc.)
     * through JavaTimeModule to handle modern Java date types properly.
     *
     * @return configured ObjectMapper for JSON processing
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);

        return mapper;
    }

    /**
     * Provides custom error handling for cache operations.
     * Determines how exceptions during cache operations are handled,
     * preventing cache errors from breaking the application.
     *
     * @return custom error handler for cache operations
     */
    @Bean
    @Override
    public CacheErrorHandler errorHandler() {
        return new RedisCacheErrorHandler();
    }

    /**
     * Defines default configuration for all Redis caches.
     * Sets global time-to-live, serialization strategy, and null value handling.
     * This configuration applies to all caches unless overridden specifically.
     *
     * @return base configuration for Redis caches
     */
    @Bean
    public RedisCacheConfiguration cacheConfiguration() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(60))
                .prefixCacheNameWith("domino:")
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));
    }


//    /**
//     * Provides specific configurations for different types of caches.
//     * Allows setting different TTLs and configurations based on cache names:
//     * - documentCache: 3 hour TTL for individual documents
//     * - reportsCache: 2 hours TTL for report collections
//     * - requestsCache: 2 hour TTL for request collections
//     *
//     * @return customizer for different cache configurations
//     */
//    @Bean
//    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
//        return builder -> builder
//                .withCacheConfiguration("documentCache",
//                        RedisCacheConfiguration.defaultCacheConfig()
//                                .entryTtl(Duration.ofHours(1)))
//                .withCacheConfiguration("reportsCache",
//                        RedisCacheConfiguration.defaultCacheConfig()
//                                .entryTtl(Duration.ofHours(1)))
//                .withCacheConfiguration("requestsCache",
//                        RedisCacheConfiguration.defaultCacheConfig()
//                                .entryTtl(Duration.ofHours(1)))
//                .withCacheConfiguration("defaultCache",
//                        RedisCacheConfiguration.defaultCacheConfig()
//                                .entryTtl(Duration.ofHours(1)));
//    }

    /**
     * Custom key generator for cache keys.
     * Creates keys in format: "ClassName:methodName:param1:param2..."
     * This ensures unique and meaningful keys for cached items based on:
     * - The class where the cached method is defined
     * - The method name
     * - The method parameters
     *
     * @return custom key generator for cache keys
     */
//    @Override
//    public KeyGenerator keyGenerator() {
//        return (target, method, params) -> {
//            StringBuilder sb = new StringBuilder();
//            sb.append(target.getClass().getSimpleName());
//            sb.append(":");
//            sb.append(method.getName());
//            for (Object param : params) {
//                sb.append(":");
//                sb.append(param.toString());
//            }
//            return sb.toString();
//        };
//    }

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheManager rcm = RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(cacheConfiguration())
                .transactionAware()
                .build();

        rcm.initializeCaches();

        // Add verification logging
        log.info("Cache manager created with configuration: {}", cacheConfiguration());
        log.info("Available caches: {}", rcm.getCacheNames());

        // Verify Redis connection
        try {
            connectionFactory.getConnection().ping();  // Use connectionFactory directly instead of redisTemplate
            log.info("Successfully connected to Redis");
        } catch (Exception e) {
            log.error("Failed to connect to Redis: {}", e.getMessage());
        }

        // Log cache settings
        log.info("Cache TTL: {}", cacheConfiguration().getTtl());
        log.info("Cache prefix: {}", cacheConfiguration().getKeyPrefixFor("documentCache"));
        log.info("Allow null values: {}", !cacheConfiguration().getAllowCacheNullValues());

        return rcm;
    }
}