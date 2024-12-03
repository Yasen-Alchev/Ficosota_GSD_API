package com.ibs.ficosota.domino.ficosota_api.service;

import com.ibs.controller.DominoController;
import com.ibs.dto.DocumentDTO;
import com.ibs.dto.IDocumentDTO;
import com.ibs.exception.DominoException;
import com.ibs.ficosota.domino.ficosota_api.aspect.SkipNotesThread;
import com.ibs.ficosota.domino.ficosota_api.model.CacheableDocumentDTO;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.*;

@Service
public class TestService {
    private static final Logger logger = LoggerFactory.getLogger(TestService.class);
    private final DominoController dominoController;
    private final CacheManager cacheManager;  // Add this field

    // Lock for document processing
    private final Object documentProcessingLock = new Object();

    @Autowired
    public TestService(DominoController dominoController, CacheManager cacheManager) {
        this.dominoController = dominoController;
        this.cacheManager = cacheManager;
    }


    @Cacheable(value = "documentCache", key = "'all_documents'")
    public List<CacheableDocumentDTO> getAllDocuments() throws NotesException, DominoException, ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();

                logger.info("Cache MISS - Fetching from Domino");

                List<Document> documents = dominoController.getAllDocuments();
                List<CacheableDocumentDTO> result = new ArrayList<>();

                for (Document doc : documents) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                logger.info("Processed {} documents for caching", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving reports: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving reports", e);
            }
        }
    }

    @Cacheable(
            value = "documentsByUnidCache",
            key = "#unids",
            unless = "#result.isEmpty()"
    )
    public List<CacheableDocumentDTO> getDocumentsByUnids(List<String> unids) throws ClientAbortException {
        logger.debug("Cache miss - Fetching {} documents from Domino", unids.size());
        List<Document> documents = null;
        List<CacheableDocumentDTO> result = new ArrayList<>();

        synchronized(documentProcessingLock) {
                try {
                    checkRequestActive();

                    documents = dominoController.getDocumentsByUnids(unids);

                for (Document doc : documents) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing document {}: {}", doc.getUniversalID(), e.getMessage());
                    }
                }

                logger.debug("Retrieved {} documents", result.size());
                return result;

            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving documents by UNIDs: {}", e.getMessage());
                throw new RuntimeException("Error retrieving documents", e);
            } finally {
                // Recycle all documents
                if (documents != null) {
                    for (Document doc : documents) {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }
            }
        }
    }

    @Cacheable(
            value = "documentCache",
            key = "#docId",
            unless = "#result == null"
    )
    public CacheableDocumentDTO getDocument(String docId) throws NotesException, ClientAbortException {
        logger.debug("Cache miss - Fetching document from Domino: {}", docId);
        Document document = null;
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();

                document = dominoController.getDocument(docId);
                if (document != null) {
                    return CacheableDocumentDTO.fromDocument(document);
                }
                return null;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            finally {
                try {
                    if (document != null) {
                        document.recycle();
                    }
                } catch (NotesException e) {
                    logger.warn("Error recycling document: {}", e.getMessage());
                }
            }
        }
    }

    @Cacheable(value = "reportsCache", key = "'all_reports'", unless = "#result.isEmpty()")
    public List<CacheableDocumentDTO> getReports() throws ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();


                logger.debug("Cache miss - Fetching reports from Domino");
                List<Document> documents = dominoController.getDocumentsFromView("AllReports");
                List<CacheableDocumentDTO> result = new ArrayList<>();

                for (Document doc : documents) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing report document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                logger.debug("Retrieved {} reports from Domino", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving reports: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving reports", e);
            }
        }
    }

    @Cacheable(value = "requestsCache", key = "'all_requests'", unless = "#result.isEmpty()")
    @SkipNotesThread
    public List<Map<String, String>> getRequests() throws ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();

                logger.debug("Cache miss - Fetching requests from Domino");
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
                        logger.error("Error processing document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                logger.debug("Retrieved {} requests from Domino", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving requests: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving requests", e);
            }
        }
    }

    public List<CacheableDocumentDTO> getChangedDocuments(Date since) throws ClientAbortException {
        logger.debug("Fetching documents modified since: {}", since);
        List<Document> documents = null;
        List<CacheableDocumentDTO> result = new ArrayList<>();
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();

                documents = dominoController.getChangedDocuments(since);
                logger.info("Found {} changed documents", documents.size());

                for (Document doc : documents) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);

                        // Update individual document cache
                        Cache documentCache = cacheManager.getCache("documentCache");
                        if (documentCache != null) {
                            documentCache.put(doc.getUniversalID(), cacheableDto);
                            logger.debug("Updated cache for document: {}", doc.getUniversalID());
                        }
                    } catch (Exception e) {
                        logger.warn("Error processing changed document: {}", e.getMessage());
                    }
                }

                // If we have changes, update the all_documents cache
                if (!result.isEmpty()) {
                    updateMainCache(result);
                }

                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving changed documents: {}", e.getMessage());
                throw new RuntimeException("Error retrieving changed documents", e);
            } finally {
                if (documents != null) {
                    for (Document doc : documents) {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }
            }
        }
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
                logger.info("Updated main cache with {} changed documents", changedDocs.size());
            }
        }
    }





    public String createDocument(DocumentDTO documentDTO) throws NotesException, ClientAbortException {
        String newUnid = dominoController.createDocument(documentDTO);

        synchronized(documentProcessingLock) {


            if (newUnid != null) {

            // Document was created successfully, update caches
                try {
                    checkRequestActive();
                    Document newDoc = dominoController.getDocument(newUnid);
                    CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(newDoc);

                    // Update single document cache
                    Cache documentCache = cacheManager.getCache("documentCache");
                    if (documentCache != null) {
                        documentCache.put(newUnid, cacheableDto);
                    }

                    // Update all documents cache if it exists
                    updateAllDocumentsCache(cacheableDto, CacheOperation.ADD);

                    newDoc.recycle();
                }
                catch (ClientAbortException e){
                    logger.debug("Client disconnected, stopping request processing");
                    throw e;
                }
                catch (Exception e) {
                    logger.error("Error updating cache after document creation: {}", e.getMessage());
                }
            }

            return newUnid;
        }
    }

    public boolean updateDocument(String docId, IDocumentDTO documentDTO) throws NotesException, DominoException, ClientAbortException {

        synchronized(documentProcessingLock) {

            boolean updated = dominoController.updateDocument(docId, documentDTO);

            if (updated) {
                // Document was updated successfully, update caches
                try {
                    checkRequestActive();

                    Document updatedDoc = dominoController.getDocument(docId);
                    CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(updatedDoc);

                    // Update single document cache
                    Cache documentCache = cacheManager.getCache("documentCache");
                    if (documentCache != null) {
                        documentCache.put(docId, cacheableDto);
                    }

                    // Update all documents cache if it exists
                    updateAllDocumentsCache(cacheableDto, CacheOperation.UPDATE);

                    updatedDoc.recycle();
                }
                catch (ClientAbortException e){
                    logger.debug("Client disconnected, stopping request processing");
                    throw e;
                }
                catch (Exception e) {
                    logger.error("Error updating cache after document update: {}", e.getMessage());
                }
            }

            return updated;
        }
    }

    public boolean deleteDocument(String docId) throws NotesException, DominoException, ClientAbortException {

        synchronized(documentProcessingLock) {

            boolean deleted = dominoController.deleteDocument(docId);

            if (deleted) {
                // Document was deleted successfully, update caches
                try {
                    checkRequestActive();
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
                catch (ClientAbortException e){
                    logger.debug("Client disconnected, stopping request processing");
                    throw e;
                }
                catch (Exception e) {
                    logger.error("Error updating cache after document deletion: {}", e.getMessage());
                }
            }

            return deleted;
        }
    }

    private enum CacheOperation {
        ADD, UPDATE, DELETE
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



    /// chat

    @Cacheable(value = "myRequestsCache", key = "'all_myRequests'", unless = "#result.isEmpty()")
    @SkipNotesThread
    public List<CacheableDocumentDTO> getMyRequests() throws ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();
                logger.debug("Cache miss - Fetching my requests from Domino");

                // Get the current user ID
                String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f"; // Replace with actual user ID

                List<Document> myRequestsDocs = dominoController.getDocumentsFromView("MyRequestsById", userId);
                List<Document> onBehalfOfDocs = dominoController.getDocumentsFromView("RequestsBySubmittedOnBehalfOf", userId);

                List<CacheableDocumentDTO> result = new ArrayList<>();

                // Process my requests
                for (Document doc : myRequestsDocs) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing my request document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                // Process requests submitted on behalf of the user
                for (Document doc : onBehalfOfDocs) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing 'on behalf of' request document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                // Sort the results by UNID in descending order
                result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));

                logger.debug("Retrieved {} my requests from Domino", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving my requests: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving my requests", e);
            }
        }
    }

    @Cacheable(value = "requestsForMeCache", key = "'all_requestsForMe'", unless = "#result.isEmpty()")
    @SkipNotesThread
    public List<CacheableDocumentDTO> getRequestsForMe() throws ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();
                logger.debug("Cache miss - Fetching requests for me from Domino");

                // Use the default user ID
                String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f";

                List<Document> assignedDocs = dominoController.getDocumentsFromView("RequestsByOwner", userId);
                List<CacheableDocumentDTO> result = new ArrayList<>();

                for (Document doc : assignedDocs) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing assigned request document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
                logger.debug("Retrieved {} requests assigned to me from Domino", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving requests for me: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving requests for me", e);
            }
        }
    }

    @Cacheable(value = "requestsFromMeCache", key = "'all_requestsFromMe'", unless = "#result.isEmpty()")
    @SkipNotesThread
    public List<CacheableDocumentDTO> getRequestsFromMe() throws ClientAbortException {
        synchronized(documentProcessingLock) {

            try {
                checkRequestActive();

                logger.debug("Cache miss - Fetching requests from me from Domino");

                String userId = "6c60e4ef-c9ce-4bfa-91ab-4e028382f50f";

                List<Document> submittedDocs = dominoController.getDocumentsFromView("RequestsByRequestor", userId);
                List<CacheableDocumentDTO> result = new ArrayList<>();

                for (Document doc : submittedDocs) {
                    try {
                        CacheableDocumentDTO cacheableDto = CacheableDocumentDTO.fromDocument(doc);
                        result.add(cacheableDto);
                    } catch (Exception e) {
                        logger.warn("Error processing submitted request document: {}", e.getMessage());
                    } finally {
                        try {
                            if (doc != null) {
                                doc.recycle();
                            }
                        } catch (NotesException e) {
                            logger.warn("Error recycling document: {}", e.getMessage());
                        }
                    }
                }

                result.sort((a, b) -> b.getUnid().compareTo(a.getUnid()));
                logger.debug("Retrieved {} requests submitted by me from Domino", result.size());
                return result;
            }
            catch (ClientAbortException e){
                logger.debug("Client disconnected, stopping request processing");
                throw e;
            }
            catch (Exception e) {
                logger.error("Error retrieving requests from me: {}", e.getMessage(), e);
                throw new RuntimeException("Error retrieving requests from me", e);
            }
        }
    }


    private void checkRequestActive() throws ClientAbortException {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null && attrs.getRequest().isAsyncStarted() &&
                attrs.getRequest().getAsyncContext().getRequest().isAsyncStarted() &&
                attrs.getRequest().getAsyncContext().getResponse().isCommitted()) {
            throw new ClientAbortException("Client disconnected");
        }
    }

}





