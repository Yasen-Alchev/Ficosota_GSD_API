package com.ibs.ficosota.domino.ficosota_api.service;

import com.ibs.controller.DominoController;
import com.ibs.dto.DocumentDTO;
import com.ibs.dto.IDocumentDTO;
import com.ibs.exception.DominoException;
import com.ibs.ficosota.domino.ficosota_api.aspect.annotation.SkipServiceAspectLock;
import com.ibs.ficosota.domino.ficosota_api.concurrent.ConcurrentDocumentProcessor;
import com.ibs.ficosota.domino.ficosota_api.enums.CacheOperation;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import lombok.extern.slf4j.Slf4j;
import lotus.domino.Document;
import lotus.domino.NotesException;
import lotus.domino.NotesThread;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DominoRequestService {

    private final DominoController dominoController;
    private final CacheManager cacheManager;
    private final ConcurrentDocumentProcessor documentProcessor;

    @Autowired
    public DominoRequestService(DominoController dominoController, CacheManager cacheManager, ConcurrentDocumentProcessor documentProcessor) {
        this.dominoController = dominoController;
        this.cacheManager = cacheManager;
        this.documentProcessor = documentProcessor;
    }

    @Cacheable(value = "requestsCache", key = "'all_requests'", unless = "#result.isEmpty()")
    public List<Map<String, String>> getRequests() throws Exception {
        log.debug("Cache miss - Fetching requests from Domino");
        List<Document> documents = dominoController.getDocumentsFromView("AllRequests");

        return documentProcessor.processDocuments(
                "getRequests-" + UUID.randomUUID(),
                documents,
                doc -> {
                    try {
                        Map<String, String> docMap = new HashMap<>();
                        Vector<?> items = doc.getItems();

                        for (Object item : items) {
                            String itemName = item.toString();
                            docMap.put(itemName, doc.getItemValue(itemName).toString());
                        }
                        return docMap;
                    } finally {
                        doc.recycle();
                    }
                }
        );
    }



    @Cacheable(value = "documentCache", key = "'all_documents'")
    public List<CacheableDocumentDTO> getAllDocuments() throws Exception {
        log.info("Cache MISS - Fetching from Domino");
        List<Document> documents = dominoController.getAllDocuments();
        return processDocuments(documents);
    }

    @Cacheable(value = "documentsByUnidCache", key = "#unids", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getDocumentsByUnids(List<String> unids) throws Exception {
        log.debug("Cache miss - Fetching {} documents from Domino", unids.size());
        List<Document> documents = dominoController.getDocumentsByUnids(unids);
        return processDocuments(documents);
    }

    @Cacheable(value = "documentCache", key = "#docId", unless = "#result == null")
    public CacheableDocumentDTO getDocument(String docId) throws Exception {
        log.debug("Cache miss - Fetching document from Domino: {}", docId);
        Document document = dominoController.getDocument(docId);
        return processDocument(document);
    }

    @Cacheable(value = "reportsCache", key = "'all_reports'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getReports() throws Exception {
        log.debug("Cache miss - Fetching reports from Domino");
        List<Document> documents = dominoController.getDocumentsFromView("AllReports");
        return processDocuments(documents);
    }

    public List<CacheableDocumentDTO> getChangedDocuments(Date since) throws Exception {
        log.debug("Fetching documents modified since: {}", since);
        List<Document> documents = dominoController.getChangedDocuments(since);
        log.info("Found {} changed documents", documents.size());

        List<CacheableDocumentDTO> result = processDocuments(documents);

        // Update individual document cache and main cache
        if (!result.isEmpty()) {
            Cache documentCache = cacheManager.getCache("documentCache");
            if (documentCache != null) {
                result.forEach(dto -> {
                    documentCache.put(dto.getUnid(), dto);
                    log.debug("Updated cache for document: {}", dto.getUnid());
                });
            }
            updateMainCache(result);
        }

        return result;
    }


    public String createDocument(DocumentDTO documentDTO) throws Exception {
        String newUnid = dominoController.createDocument(documentDTO);
        if (newUnid != null) {

             // Document was created successfully, update caches
            Document newDoc = dominoController.getDocument(newUnid);
            CacheableDocumentDTO cacheableDto = processDocument(newDoc);

            // Update single document cache
            Cache documentCache = cacheManager.getCache("documentCache");
            if (documentCache != null) {
                documentCache.put(newUnid, cacheableDto);
            }

            // Update all documents cache if it exists
            updateAllDocumentsCache(cacheableDto, CacheOperation.ADD);
        }

        return newUnid;
    }

    private void updateMainCache(List<CacheableDocumentDTO> changedDocs) {
        Cache cache = cacheManager.getCache("documentCache");
        if (cache != null) {
            // Get existing cached documents
            @SuppressWarnings("unchecked")
            List<CacheableDocumentDTO> allDocs = cache.get("all_documents", List.class);

            if (allDocs != null) {
                // Create a map for faster lookup
                Map<String, CacheableDocumentDTO> docsMap = new HashMap<>();
                allDocs.forEach(doc -> docsMap.put(doc.getUnid(), doc));

                // Update or add changed documents
                changedDocs.forEach(changedDoc ->
                        docsMap.put(changedDoc.getUnid(), changedDoc));

                // Update cache with merged results
                cache.put("all_documents", new ArrayList<>(docsMap.values()));
                log.info("Updated main cache with {} changed documents", changedDocs.size());
            }
        }
    }

    public boolean updateDocument(String docId, IDocumentDTO documentDTO) throws Exception {
        boolean updated = dominoController.updateDocument(docId, documentDTO);
        if (updated) {

            // Document was updated successfully, update caches
            Document updatedDoc = dominoController.getDocument(docId);
            CacheableDocumentDTO cacheableDto = processDocument(updatedDoc);

            // Update single document cache
            Cache documentCache = cacheManager.getCache("documentCache");
            if (documentCache != null) {
                documentCache.put(docId, cacheableDto);
            }

            // Update all documents cache if it exists
            updateAllDocumentsCache(cacheableDto, CacheOperation.UPDATE);
        }
        return updated;
    }

    public boolean deleteDocument(String docId) throws NotesException, DominoException, ClientAbortException {
        boolean deleted = dominoController.deleteDocument(docId);
        if (deleted) {
            // Document was deleted successfully, update caches
            // Remove from single document cache
            Cache documentCache = cacheManager.getCache("documentCache");
            if (documentCache != null) {
                documentCache.evict(docId);
            }

            // Update all documents cache if it exists
            updateAllDocumentsCache(docId, CacheOperation.DELETE);

            // Update the "reportsCache" cache
            updateReportsCache(docId, CacheOperation.DELETE);

            // Update the "requests" cache
            updateRequestsCache(docId, CacheOperation.DELETE);
        }

        return deleted;
    }


    @Cacheable(value = "myRequestsCache", key = "'myRequestsById_' + #userId", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getMyRequestsById(String userId) throws Exception {
        log.debug("Fetching MyRequestsById documents from Domino");

        List<Document> requests = dominoController.getDocumentsFromView("MyRequestsById", userId);
        List<CacheableDocumentDTO> result = processDocuments(requests);

        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
        log.debug("Retrieved {} MyRequestsById from Domino", result.size());

        return result;
    }

    @Cacheable(value = "myRequestsCache", key = "'requestsBySubmittedOnBehalfOf_' + #userId", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getRequestsBySubmittedOnBehalfOf(String userId) throws Exception {
        log.debug("Fetching RequestsBySubmittedOnBehalfOf documents from Domino");

        List<Document> requests = dominoController.getDocumentsFromView("RequestsBySubmittedOnBehalfOf", userId);
        List<CacheableDocumentDTO> result = processDocuments(requests);

        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
        log.debug("Retrieved {} requests submitted on behalf of me from Domino", result.size());

        return result;
    }

    @Cacheable(value = "myRequestsCache", key = "'all_requests_' + #userId", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getMyRequests(String userId) throws Exception {
        log.debug("Cache miss - Fetching my requests from cache");

        // Fetch the cached documents (these will not hit the database again)
        List<CacheableDocumentDTO> myRequestsById = getMyRequestsById(userId);
        List<CacheableDocumentDTO> requestsBySubmittedOnBehalfOf = getRequestsBySubmittedOnBehalfOf(userId);

        // Use HashSet to eliminate duplicates and sort the results
        Set<CacheableDocumentDTO> uniqueRequests = new HashSet<>(myRequestsById);
        uniqueRequests.addAll(requestsBySubmittedOnBehalfOf);

        List<CacheableDocumentDTO> result = uniqueRequests.stream()
                .sorted(Comparator.comparing(CacheableDocumentDTO::getUnid).reversed())
                .collect(Collectors.toList());

        log.debug("Retrieved {} total unique requests", result.size());
        return result;
    }

    @Cacheable(value = "requestsForMeCache", key = "'all_requestsForMe_' + #userId", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getRequestsForMe(String userId) throws Exception {

        log.debug("Cache miss - Fetching requests for me from Domino");

        List<Document> assignedDocs = dominoController.getDocumentsFromView("RequestsByOwner", userId);
        List<CacheableDocumentDTO> result = processDocuments(assignedDocs);

        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
        log.debug("Retrieved {} requests assigned to me from Domino", result.size());

        return result;
    }

    @Cacheable(value = "requestsFromMeCache", key = "'all_requestsFromMe_' + #userId", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getRequestsFromMe(String userId) throws Exception {

        log.debug("Cache miss - Fetching requests from me from Domino");

        List<Document> submittedDocs = dominoController.getDocumentsFromView("RequestsByRequestor", userId);
        List<CacheableDocumentDTO> result = processDocuments(submittedDocs);

        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));

        log.debug("Retrieved {} requests submitted by me from Domino", result.size());

        return result;
    }

    private void updateAllDocumentsCache(Object input, CacheOperation operation) {
        Cache cache = cacheManager.getCache("documentCache");
        if (cache != null) {
            @SuppressWarnings("unchecked")
            List<CacheableDocumentDTO> allDocs = cache.get("all_documents", List.class);

            if (allDocs != null) {
                List<CacheableDocumentDTO> updatedList = new ArrayList<>(allDocs);

                switch (operation) {
                    case ADD:
                        updatedList.add((CacheableDocumentDTO) input);
                        break;

                    case UPDATE:
                        CacheableDocumentDTO updateDoc = (CacheableDocumentDTO) input;
                        int updateIndex = -1;
                        for (int i = 0; i < updatedList.size(); i++) {
                            if (updatedList.get(i).getUnid().equals(updateDoc.getUnid())) {
                                updateIndex = i;
                                break;
                            }
                        }
                        if (updateIndex != -1) {
                            updatedList.set(updateIndex, updateDoc);
                        }
                        break;

                    case DELETE:
                        String deleteUnid = (String) input;
                        updatedList.removeIf(doc -> doc.getUnid().equals(deleteUnid));
                        break;
                }

                cache.put("all_documents", updatedList);
            }
        }
    }

    private void updateReportsCache(Object input, CacheOperation operation) {
        Cache reportsCache = cacheManager.getCache("reportsCache");
        if (reportsCache != null) {
            @SuppressWarnings("unchecked")
            List<CacheableDocumentDTO> allReports = reportsCache.get("all_reports", List.class);

            if (allReports != null) {
                List<CacheableDocumentDTO> updatedList = new ArrayList<>(allReports);

                switch (operation) {
                    case ADD:
                        updatedList.add((CacheableDocumentDTO) input);
                        break;

                    case UPDATE:
                        CacheableDocumentDTO updateDoc = (CacheableDocumentDTO) input;
                        int updateIndex = -1;
                        for (int i = 0; i < updatedList.size(); i++) {
                            if (updatedList.get(i).getUnid().equals(updateDoc.getUnid())) {
                                updateIndex = i;
                                break;
                            }
                        }
                        if (updateIndex != -1) {
                            updatedList.set(updateIndex, updateDoc);
                        }
                        break;

                    case DELETE:
                        String deleteUnid = (String) input;
                        updatedList.removeIf(doc -> doc.getUnid().equals(deleteUnid));
                        break;
                }

                reportsCache.put("all_reports", updatedList);
            }
        }
    }

    private void updateRequestsCache(Object input, CacheOperation operation) {
        Cache requestsCache = cacheManager.getCache("requests");
        if (requestsCache != null) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> allRequests = requestsCache.get("requests", List.class);

            if (allRequests != null) {
                List<Map<String, String>> updatedList = new ArrayList<>(allRequests);

                switch (operation) {
                    case ADD:
                        // Not applicable for the "requests" cache
                        break;

                    case UPDATE:
                        // Not applicable for the "requests" cache
                        break;

                    case DELETE:
                        String deleteUnid = (String) input;
                        updatedList.removeIf(doc -> doc.containsValue(deleteUnid));
                        break;
                }

                requestsCache.put("requests", updatedList);
            }
        }
    }

    public boolean checkRedisHealth() {
        try {
            String testKey = "health_check";
            String testValue = "test";
            Cache cache = cacheManager.getCache("documentCache");

            if (cache != null) {
                cache.put(testKey, testValue);
                String retrieved = cache.get(testKey, String.class);
                cache.evict(testKey);

                return testValue.equals(retrieved);
            }
            return false;
        } catch (Exception e) {
            log.error("Redis health check failed", e);
            return false;
        }
    }

    @SkipServiceAspectLock
    public void clearAllCaches() {
        Set<String> cacheNames = new HashSet<>(Arrays.asList(
                "documentCache",
                "documentsCache",
                "reportsCache",
                "requestsCache",
                "myRequestsCache",
                "requestsForMeCache",
                "requestsFromMeCache"
        ));

        cacheNames.forEach(cacheName -> {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
                log.info("Cleared cache: {}", cacheName);
            }
        });
    }


    private List<CacheableDocumentDTO> processDocuments(List<Document> documents) throws Exception {
        String callerMethod = StackWalker.getInstance()
                .walk(frames -> frames.skip(1).findFirst())
                .map(StackWalker.StackFrame::getMethodName)
                .orElse("unknown");

        return documentProcessor.processDocuments(
                callerMethod,
                documents,
                doc -> {
                    try {
                        return CacheableDocumentDTO.fromDocument(doc);
                    } finally {
                        doc.recycle();
                    }
                }
        );
    }

    private CacheableDocumentDTO processDocument(Document doc) throws Exception {
        String callerMethod = StackWalker.getInstance()
                .walk(frames -> frames.skip(1).findFirst())
                .map(StackWalker.StackFrame::getMethodName)
                .orElse("unknown");

        return documentProcessor.processDocuments(
                callerMethod,
                Collections.singletonList(doc),
                document -> {
                    try {
                        return CacheableDocumentDTO.fromDocument(document);
                    } finally {
                        document.recycle();
                    }
                }
        ).get(0);
    }


}





