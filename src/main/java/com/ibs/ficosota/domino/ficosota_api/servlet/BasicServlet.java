package com.ibs.ficosota.domino.ficosota_api.servlet;
import com.ibs.controller.DominoController;
import com.ibs.dto.DocumentDTO;
import com.ibs.ficosota.domino.ficosota_api.cache.DominoRedisCache;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import com.ibs.ficosota.domino.ficosota_api.service.TestService;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "http://localhost:3000") // Next.js app URL
@RequestMapping(path = "/api/v1/ficosota", produces = "application/json")
public class BasicServlet {

    private static final Logger logger = LoggerFactory.getLogger(BasicServlet.class);

    private final DominoController dominoController;
    private final DominoRedisCache dominoRedisCache;
    private final TestService testService;


    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public BasicServlet(@Lazy DominoController dominoController, DominoRedisCache dominoRedisCache, TestService testService) {
        this.dominoController = dominoController;
        this.dominoRedisCache = dominoRedisCache;
        this.testService = testService;
    }


    @GetMapping("/document/{docId}")
    public ResponseEntity<?> getDocument(@PathVariable String docId) {
        try {
            CacheableDocumentDTO document = testService.getDocument(docId);
            if (document != null) {
                return ResponseEntity.ok(document);
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error retrieving document {}: {}", docId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

//    @GetMapping("/requests")
//    @Cacheable(value="requests", key = "'requests'")
//    public ResponseEntity<List<Map<String, String>>> getRequests() {
//        try {
//            // Try to get from cache first if Redis is available
//            if (dominoRedisCache.isRedisAlive()) {
//                Optional<List<DocumentDTO>> cachedDocs = dominoRedisCache.getRequests();
//                if (cachedDocs.isPresent()) {
//                    logger.debug("Cache hit for requests");
//                    List<Map<String, String>> result = new ArrayList<>();
//                    for (DocumentDTO dto : cachedDocs.get()) {
//                        Map<String, String> stringMap = new HashMap<>();
//                        for (Map.Entry<String, Object> entry : dto.getFields().entrySet()) {
//                            stringMap.put(entry.getKey(),
//                                    entry.getValue() != null ? entry.getValue().toString() : "");
//                        }
//                        result.add(stringMap);
//                    }
//                    return ResponseEntity.ok(result);
//                }
//            }
//
//            // Get from Domino if cache miss or Redis unavailable
//            logger.debug("Fetching documents from Domino");
//            List<Document> documents = dominoController.getDocumentsFromView("AllRequests");
//            List<Map<String, String>> result = new ArrayList<>(documents.size());
//            List<DocumentDTO> dtosToCache = new ArrayList<>();
//
//            for (Document doc : documents) {
//                try {
//                    Map<String, String> docMap = new HashMap<>();
//                    Vector<?> items = doc.getItems();
//
//                    for (Object item : items) {
//                        String itemName = item.toString();
//                        docMap.put(itemName, doc.getItemValue(itemName).toString());
//                    }
//
//                    result.add(docMap);
//
//                    // Create DTO for caching
//                    DocumentDTO dto = new DocumentDTO(doc);
//                    dtosToCache.add(dto);
//
//                    doc.recycle();
//                } catch (NotesException e) {
//                    logger.error("Error processing document", e);
//                }
//            }
//
//            // Try to cache results if Redis is available
//            if (dominoRedisCache.isRedisAlive()) {
//                try {
//                    dominoRedisCache.cacheRequests(dtosToCache);
//                } catch (Exception e) {
//                    logger.warn("Failed to cache results, continuing with response");
//                }
//            }
//
//            return ResponseEntity.ok(result);
//        } catch (Exception e) {
//            logger.error("Error retrieving documents", e);
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
//        }
//    }

    @GetMapping("/requests")
    public ResponseEntity<List<Map<String, String>>> getRequests() {
        try {
            List<Map<String, String>> requests = testService.getRequests();
            return ResponseEntity.ok(requests);
        } catch (Exception e) {
            logger.error("Error retrieving requests: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/alls")
    public ResponseEntity<List<Map<String, String>>> getAllDocumentss() {
        try {
            List<CacheableDocumentDTO> documents = testService.getAllDocuments();

            List<Map<String, String>> result = documents.stream()
                    .map(dto -> {
                        Map<String, String> stringMap = new HashMap<>();
                        dto.getFields().forEach((key, value) ->
                                stringMap.put(key, value != null ? value.toString() : ""));
                        return stringMap;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error retrieving documents: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.emptyList());
        }
    }

    @GetMapping("/myRequests")
    public ResponseEntity<List<CacheableDocumentDTO>> getMyRequests() {
        try {
            List<CacheableDocumentDTO> myRequests = testService.getMyRequests();
            return ResponseEntity.ok(myRequests);
        } catch (Exception e) {
            logger.error("Error retrieving my requests: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/requestsForMe")
    public ResponseEntity<List<CacheableDocumentDTO>> getRequestsForMe() {
        try {
            List<CacheableDocumentDTO> requestsForMe = testService.getRequestsForMe();
            return ResponseEntity.ok(requestsForMe);
        } catch (Exception e) {
            logger.error("Error retrieving requests for me: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/requestsFromMe")
    public ResponseEntity<List<CacheableDocumentDTO>> getRequestsFromMe() {
        try {
            List<CacheableDocumentDTO> requestsFromMe = testService.getRequestsFromMe();
            return ResponseEntity.ok(requestsFromMe);
        } catch (Exception e) {
            logger.error("Error retrieving requests from me: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


    //    ---------
    @GetMapping("/reports")
    public ResponseEntity<List<Map<String, Object>>> getReports() {
        try {
            List<CacheableDocumentDTO> reports = testService.getReports();
            if (reports.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            // Convert CacheableDocumentDTO to Map for response
            List<Map<String, Object>> result = reports.stream()
                    .map(dto -> dto.getFields())
                    .collect(Collectors.toList());

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error retrieving reports", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


    @GetMapping("/cache/cleanup")
    @CacheEvict(value = {
            "documentCache",
            "documentsCache",
            "reportsCache"
    }, allEntries = true)
    public ResponseEntity<String> cleanupCache() {
        try {
            // Clear all keys
            Set<String> keys = redisTemplate.keys("*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                logger.info("Cleared {} keys from Redis", keys.size());
            }
            return ResponseEntity.ok("Redis cache completely cleared");
        } catch (Exception e) {
            logger.error("Error clearing cache", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error clearing cache: " + e.getMessage());
        }
    }

    @GetMapping("/cache/clear")
    @CacheEvict(value = "allDocuments", allEntries = true)
    public ResponseEntity<String> clearCache() {
        try {
            dominoRedisCache.clearCache();
            return ResponseEntity.ok("Cache cleared successfully");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error clearing cache: " + e.getMessage());
        }
    }


    @GetMapping("/redis/health")
    public ResponseEntity<String> checkRedisHealth() {
        try {
            boolean isHealthy = dominoRedisCache.isRedisAlive();
            if (isHealthy) {
                return ResponseEntity.ok("Redis is connected and working properly");
            } else {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Redis test failed: value mismatch");
            }
        } catch (Exception e) {
            logger.error("Redis health check failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Redis connection failed: " + e.getMessage());
        }
    }

    /*
     * Accepts both timestamps (long values) or dates (dd.MM.yyyy) as string value
     * GET /changes?since=1700438400000  (timestamp)
     * GET /changes?since=20.11.2024     (date string)
     */
    @GetMapping("/changes")
    public ResponseEntity<List<CacheableDocumentDTO>> getChanges(
            @RequestParam(required = false) String since) {
        try {
            Date sinceDate;
            if (since != null) {
                sinceDate = parseDate(since);
            } else {
                // Default to last 24 hours if no date provided
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.DAY_OF_MONTH, -1);
                sinceDate = cal.getTime();
            }

            List<CacheableDocumentDTO> changes = testService.getChangedDocuments(sinceDate);

            if (changes.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            return ResponseEntity.ok(changes);
        } catch (Exception e) {
            logger.error("Failed to fetch changes: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /*
    * Parses a date string into a Date object.
    * GET /changes?since=1700438400000  (timestamp)
    * GET /changes?since=20.11.2024     (date string)
     */
    private Date parseDate(String dateStr) {
        try {
            // Try parsing as long (timestamp)
            try {
                long timestamp = Long.parseLong(dateStr);
                return new Date(timestamp);
            } catch (NumberFormatException e) {
                // Not a timestamp, try as date string
            }

            // Try parsing as date string
            SimpleDateFormat formatter = new SimpleDateFormat("dd.MM.yyyy");
            return formatter.parse(dateStr);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Invalid date format. Use either timestamp or dd.MM.yyyy format", e);
        }
    }

    @PostMapping("/batch")
    public ResponseEntity<List<CacheableDocumentDTO>> getDocumentsByUnids(@RequestBody List<String> unids) {
        try {
            List<CacheableDocumentDTO> documents = testService.getDocumentsByUnids(unids);
            if (documents.isEmpty()) {
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.ok(documents);
        } catch (Exception e) {
            logger.error("Failed to fetch documents by UNIDs", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }



    @GetMapping("/all2")
    @Cacheable(value = "allDocumentsString", key = "'all_documents_string'")
    public ResponseEntity<String> getAllDocuments2() {
        try {
            List<Document> documents = dominoController.getAllDocuments();
            StringBuilder result = new StringBuilder(documents.size() * 500);
            result.append('[');

            boolean first = true;
            for (Document doc : documents) {
                try {
                    if (!first) {
                        result.append(',');
                    }
                    first = false;

                    result.append('{');
                    Vector<?> items = doc.getItems();
                    boolean firstItem = true;

                    for (Object item : items) {
                        String itemName = item.toString();
                        String value = doc.getItemValueString(itemName);

                        // Skip if value is empty
                        if (value == null || value.isEmpty()) {
                            continue;
                        }

                        if (firstItem) {
                            firstItem = false;
                        } else {
                            result.append(',');
                        }

                        // Escape the value properly
                        value = value.replace("\\", "\\\\")
                                .replace("\"", "\\\"")
                                .replace("\r", "\\r")
                                .replace("\n", "\\n")
                                .replace("\t", "\\t")
                                .replace("\b", "\\b")
                                .replace("\f", "\\f");

                        result.append('"')
                                .append(itemName)
                                .append("\":\"")
                                .append(value)
                                .append('"');
                    }

                    result.append('}');
                    doc.recycle();

                } catch (NotesException e) {
                    logger.error("Error processing document", e);
                }
            }
            result.append(']');

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(result.toString());

        } catch (Exception e) {
            logger.error("Error retrieving documents", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("[]");
        }
    }

    @GetMapping("/all")
    @Cacheable(
            value = "documentsCache",
            key = "'all_documents'",
            unless = "#result == null || #result.isEmpty()"
    )
    public ResponseEntity<List<Map<String, String>>> getAllDocuments() {
        try {
            logger.debug("Fetching all documents from Domino");
            List<Document> documents = dominoController.getAllDocuments();
            List<Map<String, String>> result = new ArrayList<>(documents.size());

            for (Document doc : documents) {
                try {
                    Map<String, String> docMap = new HashMap<>();
                    Vector<?> items = doc.getItems();

                    for (Object item : items) {
                        String itemName = item.toString();
                        docMap.put(itemName, doc.getItemValue(itemName).toString());
                    }

                    result.add(docMap);
                    doc.recycle();
                } catch (NotesException e) {
                    logger.error("Error processing document", e);
                }
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error retrieving documents", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


    // general exception handler
    @ControllerAdvice
    static class GlobalExceptionHandler {
        @ExceptionHandler(Exception.class)
        public ResponseEntity<String> handleException(Exception e) {
            logger.error("Unexpected error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("An unexpected error occurred");
        }

        @ExceptionHandler(NotesException.class)
        public ResponseEntity<String> handleNotesException(NotesException e) {
            logger.error("Notes error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("A Domino error occurred");
        }
    }



    @PostMapping("/document")
    public ResponseEntity<String> createDocument(@RequestBody DocumentDTO documentDTO) {  // Change IDocumentDTO to DocumentDTO
        try {
            String newUnid = testService.createDocument(documentDTO);
            return ResponseEntity.ok(newUnid);
        } catch (Exception e) {
            logger.error("Error creating document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/document/{docId}")
    public ResponseEntity<Void> updateDocument(
            @PathVariable String docId,
            @RequestBody DocumentDTO documentDTO) {
        try {
            boolean updated = testService.updateDocument(docId, documentDTO);
            if (updated) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error updating document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/document/{docId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String docId) {
        try {
            boolean deleted = testService.deleteDocument(docId);
            if (deleted) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error deleting document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

}


