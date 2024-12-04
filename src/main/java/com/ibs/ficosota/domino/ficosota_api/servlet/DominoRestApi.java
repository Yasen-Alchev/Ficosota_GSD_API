package com.ibs.ficosota.domino.ficosota_api.servlet;
import com.ibs.dto.DocumentDTO;
import com.ibs.ficosota.domino.ficosota_api.cache.DominoRedisCache;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import com.ibs.ficosota.domino.ficosota_api.service.DominoRequestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@CrossOrigin(origins = "http://localhost:3000") // Next.js app URL
@RequestMapping(path = "/api/v1/ficosota", produces = "application/json")
public class DominoRestApi {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final DominoRedisCache dominoRedisCache;
    private final DominoRequestService dominoRequestService;

    @Autowired
    public DominoRestApi(DominoRedisCache dominoRedisCache, DominoRequestService dominoRequestService) {
        this.dominoRedisCache = dominoRedisCache;
        this.dominoRequestService = dominoRequestService;
    }

    @GetMapping("/all")
    public ResponseEntity<List<Map<String, String>>> getAllDocumentss() {
        try {
            List<CacheableDocumentDTO> documents = dominoRequestService.getAllDocuments();

            List<Map<String, String>> result = documents.stream()
                    .map(dto -> {
                        Map<String, String> stringMap = new HashMap<>();
                        dto.getCleanFields().forEach((key, value) ->
                                stringMap.put(key, value != null ? value.toString() : ""));
                        return stringMap;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(result);
        }
        catch (Exception e) {
            log.error("Error retrieving documents: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.emptyList());
        }
    }

    @GetMapping("/document/{docId}")
    public ResponseEntity<?> getDocument(@PathVariable String docId) {
        try {
            CacheableDocumentDTO document = dominoRequestService.getDocument(docId);
            if (document != null) {
                return ResponseEntity.ok(document);
            }
            return ResponseEntity.notFound().build();
        }
        catch (Exception e) {
            log.error("Error retrieving document {}: {}", docId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/requests")
    public ResponseEntity<List<Map<String, String>>> getRequests() {
        try {
            List<Map<String, String>> requests = dominoRequestService.getRequests();
            return ResponseEntity.ok(requests);
        }
        catch (Exception e) {
            log.error("Error retrieving requests: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/myRequests")
    public ResponseEntity<List<CacheableDocumentDTO>> getMyRequests() {
        try {
            List<CacheableDocumentDTO> myRequests = dominoRequestService.getMyRequests();
            return ResponseEntity.ok(myRequests);
        }
        catch (Exception e) {
            log.error("Error retrieving my requests: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/requestsForMe")
    public ResponseEntity<List<CacheableDocumentDTO>> getRequestsForMe() {
        try {
            List<CacheableDocumentDTO> requestsForMe = dominoRequestService.getRequestsForMe();
            return ResponseEntity.ok(requestsForMe);
        }
        catch (Exception e) {
            log.error("Error retrieving requests for me: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/requestsFromMe")
    public ResponseEntity<List<CacheableDocumentDTO>> getRequestsFromMe() {
        try {
            List<CacheableDocumentDTO> requestsFromMe = dominoRequestService.getRequestsFromMe();
            return ResponseEntity.ok(requestsFromMe);
        }
        catch (Exception e) {
            log.error("Error retrieving requests from me: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/reports")
    public ResponseEntity<List<Map<String, Object>>> getReports() {
        try {
            List<CacheableDocumentDTO> reports = dominoRequestService.getReports();
            if (reports.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            // Convert CacheableDocumentDTO to Map for response
            List<Map<String, Object>> result = reports.stream()
                    .map(dto -> dto.getCleanFields())
                    .collect(Collectors.toList());

            return ResponseEntity.ok(result);
        }
        catch (Exception e) {
            log.error("Error retrieving reports", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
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

            List<CacheableDocumentDTO> changes = dominoRequestService.getChangedDocuments(sinceDate);

            if (changes.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            return ResponseEntity.ok(changes);
        }
        catch (Exception e) {
            log.error("Failed to fetch changes: {}", e.getMessage(), e);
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



//    __________________________________________________________________________________________________


    // Post mappings

    @PostMapping("/batch")
    public ResponseEntity<List<CacheableDocumentDTO>> getDocumentsByUnids(@RequestBody List<String> unids) {
        try {
            List<CacheableDocumentDTO> documents = dominoRequestService.getDocumentsByUnids(unids);
            if (documents.isEmpty()) {
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.ok(documents);
        }
        catch (Exception e) {
            log.error("Failed to fetch documents by UNIDs", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


    @PostMapping("/document")
    public ResponseEntity<String> createDocument(@RequestBody DocumentDTO documentDTO) {  // Change IDocumentDTO to DocumentDTO
        try {
            String newUnid = dominoRequestService.createDocument(documentDTO);
            return ResponseEntity.ok(newUnid);
        } catch (Exception e) {
            log.error("Error creating document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

//    __________________________________________________________________________________________________


    // Put mappings

    @PutMapping("/document/{docId}")
    public ResponseEntity<Void> updateDocument(
            @PathVariable String docId,
            @RequestBody DocumentDTO documentDTO) {
        try {
            boolean updated = dominoRequestService.updateDocument(docId, documentDTO);
            if (updated) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error updating document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

//    __________________________________________________________________________________________________


    // Delete mappings

    @DeleteMapping("/document/{docId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String docId) {
        try {
            boolean deleted = dominoRequestService.deleteDocument(docId);
            if (deleted) {
                return ResponseEntity.ok().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error deleting document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }


//    __________________________________________________________________________________________________


    // Clearing cache & health & check functions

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
                log.info("Cleared {} keys from Redis", keys.size());
            }
            return ResponseEntity.ok("Redis cache completely cleared");
        }
        catch (Exception e) {
            log.error("Error clearing cache", e);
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
            log.error("Redis health check failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Redis connection failed: " + e.getMessage());
        }
    }


}


