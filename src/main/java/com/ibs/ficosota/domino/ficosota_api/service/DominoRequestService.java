package com.ibs.ficosota.domino.ficosota_api.service;

import com.ibs.controller.DominoController;
import com.ibs.dto.DocumentDTO;
import com.ibs.dto.IDocumentDTO;
import com.ibs.exception.DominoException;
import com.ibs.ficosota.domino.ficosota_api.aspect.annotation.SkipServiceAspectLock;
import com.ibs.ficosota.domino.ficosota_api.enums.CacheOperation;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import lombok.extern.slf4j.Slf4j;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class DominoRequestService {

    private final DominoController dominoController;
    private final CacheManager cacheManager;  // Add this field

    @Autowired
    public DominoRequestService(DominoController dominoController, CacheManager cacheManager) {
        this.dominoController = dominoController;
        this.cacheManager = cacheManager;
    }

    @Cacheable(value = "requestsCache", key = "'all_requests'", unless = "#result.isEmpty()")
    public List<Map<String, String>> getRequests() throws ClientAbortException, NotesException, DominoException {
        log.debug("Cache miss - Fetching requests from Domino");
        List<Document> documents = dominoController.getDocumentsFromView("AllRequests");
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
            } catch (NotesException e) {
                log.error("Error processing document: {}", e.getMessage());
            } finally {
               recycleDocument(doc);
            }
        }
        log.debug("Retrieved {} requests from Domino", result.size());
        return result;
    }


    @Cacheable(value = "documentCache", key = "'all_documents'")
    public List<CacheableDocumentDTO> getAllDocuments() throws NotesException, DominoException, ClientAbortException {
        log.info("Cache MISS - Fetching from Domino");
        List<Document> documents = dominoController.getAllDocuments();
        return processDocuments(documents);
    }

    @Cacheable(value = "documentsByUnidCache", key = "#unids", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getDocumentsByUnids(List<String> unids) throws NotesException, ClientAbortException {
        log.debug("Cache miss - Fetching {} documents from Domino", unids.size());
        List<Document> documents = dominoController.getDocumentsByUnids(unids);
        return processDocuments(documents);
    }

    @Cacheable(value = "documentCache", key = "#docId", unless = "#result == null")
    public CacheableDocumentDTO getDocument(String docId) throws NotesException, ClientAbortException {
        log.debug("Cache miss - Fetching document from Domino: {}", docId);
        Document document = dominoController.getDocument(docId);
        return processDocument(document);
    }

    @Cacheable(value = "reportsCache", key = "'all_reports'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getReports() throws NotesException, DominoException, ClientAbortException {
        log.debug("Cache miss - Fetching reports from Domino");
        List<Document> documents = dominoController.getDocumentsFromView("AllReports");
        return processDocuments(documents);
    }

    public List<CacheableDocumentDTO> getChangedDocuments(Date since) throws ClientAbortException, NotesException, DominoException {
        log.debug("Fetching documents modified since: {}", since);
        List<CacheableDocumentDTO> result = new ArrayList<>();

        List<Document> documents = dominoController.getChangedDocuments(since);
        log.info("Found {} changed documents", documents.size());

        for (Document doc : documents) {
            try {
                CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                result.add(cacheableDto);

                // Update individual document cache
                Cache documentCache = cacheManager.getCache("documentCache");
                if (documentCache != null) {
                    documentCache.put(doc.getUniversalID(), cacheableDto);
                    log.debug("Updated cache for document: {}", doc.getUniversalID());
                }
            } catch (Exception e) {
                log.warn("Error processing changed document: {}", e.getMessage());
            }
            recycleDocument(doc);
        }

        // If we have changes, update the all_documents cache
        if (!result.isEmpty()) {
            updateMainCache(result);
        }

        return result;
    }

    public String createDocument(DocumentDTO documentDTO) throws NotesException, ClientAbortException {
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

    public boolean updateDocument(String docId, IDocumentDTO documentDTO) throws NotesException, DominoException, ClientAbortException {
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



    @Cacheable(value = "myRequestsCache", key = "'all_myRequests'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getMyRequests() throws ClientAbortException, NotesException, DominoException {
        log.debug("Cache miss - Fetching my requests from Domino");

        // Get the current user ID
        String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f"; // Replace with actual user ID
        List<CacheableDocumentDTO> result = new ArrayList<>();

        List<Document> myRequestsDocs = dominoController.getDocumentsFromView("MyRequestsById", userId);
        List<Document> onBehalfOfDocs = dominoController.getDocumentsFromView("RequestsBySubmittedOnBehalfOf", userId);

        result.addAll(processDocuments(myRequestsDocs));
        result.addAll(processDocuments(onBehalfOfDocs));

        // Sort the results by UNID in descending order
        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));

        log.debug("Retrieved {} my requests from Domino", result.size());
        return result;
    }

    @Cacheable(value = "requestsForMeCache", key = "'all_requestsForMe'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getRequestsForMe() throws ClientAbortException, NotesException, DominoException {

        log.debug("Cache miss - Fetching requests for me from Domino");

        // Use the default user ID
        String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f";

        List<Document> assignedDocs = dominoController.getDocumentsFromView("RequestsByOwner", userId);
        List<CacheableDocumentDTO> result = processDocuments(assignedDocs);

        result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
        log.debug("Retrieved {} requests assigned to me from Domino", result.size());

        return result;
    }

    @Cacheable(value = "requestsFromMeCache", key = "'all_requestsFromMe'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getRequestsFromMe() throws ClientAbortException, NotesException, DominoException {

        log.debug("Cache miss - Fetching requests from me from Domino");
        String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f";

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


    @SkipServiceAspectLock
    private List<CacheableDocumentDTO> processDocuments(List<Document> documents) {
        List<CacheableDocumentDTO> cachedDocuments = new ArrayList<>();
            for (Document doc : documents) {
                try {
                    CacheableDocumentDTO dto = CacheableDocumentDTO.fromDocument(doc);
                    cachedDocuments.add(dto);
                } catch (Exception e) {
                    log.warn("Failed to process document: {}", e.getMessage());
                } finally {
                    recycleDocument(doc);
                }
            }
            log.info("Successfully processed and cached {} documents", cachedDocuments.size());
            return cachedDocuments;
    }

    @SkipServiceAspectLock
    private CacheableDocumentDTO processDocument(Document doc) {
            try {
                return CacheableDocumentDTO.fromDocument(doc);
            } catch (Exception e) {
                log.warn("Failed to process document: {}", e.getMessage());
                return null;
            } finally {
                recycleDocument(doc);
            }
    }

    @SkipServiceAspectLock
    private void recycleDocument(Document doc) {
        if (doc != null) {
            try {
                doc.recycle();
            } catch (NotesException e) {
                log.warn("Error recycling document: {}", e.getMessage());
            }
        }
    }

}





