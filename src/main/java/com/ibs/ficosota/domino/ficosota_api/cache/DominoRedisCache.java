package com.ibs.ficosota.domino.ficosota_api.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibs.dto.DocumentDTO;
import io.lettuce.core.RedisConnectionException;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class DominoRedisCache {

    private static final Logger logger = LoggerFactory.getLogger(DominoRedisCache.class);
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private static final String DOCUMENT_KEY_PREFIX = "domino:doc:";
    private static final String ALL_DOCUMENTS_KEY = "domino:all_docs";
    private static final Duration CACHE_DURATION = Duration.ofHours(1);

    @Autowired
    public DominoRedisCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    private static class CacheableDocument {
        public String unid;
        public String form;
        public Map<String, String> fields = new HashMap<>();

        public static CacheableDocument fromDocumentDTO(DocumentDTO dto) {
            CacheableDocument doc = new CacheableDocument();
            doc.unid = dto.getUnid();
            doc.form = dto.getForm();

            if (dto.getFields() != null) {
                dto.getFields().forEach((key, value) ->
                        doc.fields.put(key, value != null ? value.toString() : null)
                );
            }
            return doc;
        }

        public DocumentDTO toDocumentDTO() {
            DocumentDTO dto = new DocumentDTO();
            dto.setUnid(unid);
            dto.setForm(form);

            Map<String, Object> dtoFields = new HashMap<>();
            fields.forEach((key, value) -> dtoFields.put(key, value));
            dto.setFields(dtoFields);

            return dto;
        }
    }

    public void cacheDocument(DocumentDTO document) {
        try {
            if (document == null) return;

            String key = DOCUMENT_KEY_PREFIX + document.getUnid();
            CacheableDocument cacheDoc = CacheableDocument.fromDocumentDTO(document);
            String json = objectMapper.writeValueAsString(cacheDoc);
            redisTemplate.opsForValue().set(key, json, CACHE_DURATION);
            logger.debug("Cached document with UNID: {}", document.getUnid());
        } catch (Exception e) {
            logger.error("Error caching document: {}", e.getMessage());
        }
    }

    public void cacheAllDocuments(List<DocumentDTO> documents) {
        try {
            if (documents == null) return;

            List<CacheableDocument> cacheDocs = documents.stream()
                    .filter(Objects::nonNull)
                    .map(CacheableDocument::fromDocumentDTO)
                    .toList();

            String json = objectMapper.writeValueAsString(cacheDocs);
            redisTemplate.opsForValue().set(ALL_DOCUMENTS_KEY, json, CACHE_DURATION);
            logger.debug("Cached {} documents", documents.size());
        } catch (Exception e) {
            logger.error("Error caching all documents: {}", e.getMessage());
        }
    }

    public Optional<DocumentDTO> getDocument(String unid) {
        try {
            String key = DOCUMENT_KEY_PREFIX + unid;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                CacheableDocument cacheDoc = objectMapper.readValue(json, CacheableDocument.class);
                return Optional.of(cacheDoc.toDocumentDTO());
            }
            return Optional.empty();
        } catch (Exception e) {
            logger.error("Error retrieving document from cache: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public Optional<List<DocumentDTO>> getAllDocuments() {
        try {
            String json = redisTemplate.opsForValue().get(ALL_DOCUMENTS_KEY);
            if (json != null) {
                List<CacheableDocument> cacheDocs = objectMapper.readValue(json,
                        new TypeReference<List<CacheableDocument>>() {});

                List<DocumentDTO> docs = cacheDocs.stream()
                        .map(CacheableDocument::toDocumentDTO)
                        .toList();

                return Optional.of(docs);
            }
            return Optional.empty();
        } catch (Exception e) {
            logger.error("Error retrieving all documents from cache: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void clearCache() {
        try {
            Set<String> keys = redisTemplate.keys(DOCUMENT_KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
            redisTemplate.delete(ALL_DOCUMENTS_KEY);
            logger.info("Cache cleared");
        } catch (Exception e) {
            logger.error("Error clearing cache: {}", e.getMessage());
        }
    }

    public boolean isRedisAlive() {
        try {
            String testKey = "test:health";
            String testValue = "OK-" + System.currentTimeMillis();

            redisTemplate.opsForValue().set(testKey, testValue, Duration.ofMinutes(1));
            String retrieved = redisTemplate.opsForValue().get(testKey);

            return testValue.equals(retrieved);
        } catch (Exception e) {
            logger.error("Redis health check failed: {}", e.getMessage());
            return false;
        }
    }
}