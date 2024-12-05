package com.ibs.ficosota.domino.ficosota_api.concurrent;

import com.ibs.ficosota.domino.ficosota_api.exception.ConcurrentRequestException;
import com.ibs.ficosota.domino.ficosota_api.exception.DocumentProcessingException;
import lotus.domino.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Component
public class ConcurrentDocumentProcessor {
    private final Set<String> activeRequests = Collections.synchronizedSet(new HashSet<>());
    private final ConcurrentHashMap<String, ReentrantLock> documentLocks = new ConcurrentHashMap<>();
    private static final long DOCUMENT_LOCK_TIMEOUT = 5;

    public <T> List<T> processDocuments(
            String requestKey,
            List<Document> documents,
            DocumentProcessor<T> processor) throws Exception {

        if (!activeRequests.add(requestKey)) {
            throw new ConcurrentRequestException("Request " + requestKey + " is already being processed");
        }

        List<T> results = new ArrayList<>();
        Map<String, Document> remainingDocs = new HashMap<>();

        try {
            // First pass - try to process all documents immediately
            for (Document doc : documents) {
                String unid = doc.getUniversalID();
                if (tryProcessDocument(unid, doc, processor, results)) {
                    log.debug("Processed document {} in first pass", unid);
                } else {
                    remainingDocs.put(unid, doc);
                    log.debug("Document {} locked, added to second pass", unid);
                }
            }

            // Process remaining locked documents
            if (!remainingDocs.isEmpty()) {
                processRemainingDocuments(remainingDocs, processor, results);
            }

            return results;
        } finally {
            activeRequests.remove(requestKey);
            // Clean up any remaining documents
            for (Document doc : remainingDocs.values()) {
                try {
                    doc.recycle();
                } catch (Exception e) {
                    log.warn("Error recycling document: {}", e.getMessage());
                }
            }
        }
    }

    private <T> boolean tryProcessDocument(String unid, Document doc,
                                           DocumentProcessor<T> processor,
                                           List<T> results) {
        ReentrantLock lock = documentLocks.computeIfAbsent(unid, k -> new ReentrantLock());

        try {
            if (lock.tryLock(DOCUMENT_LOCK_TIMEOUT, TimeUnit.SECONDS)) {
                log.debug("Lock acquired for document: {}", unid);
                try {
                    T result = processor.process(doc);
                    synchronized (results) {
                        results.add(result);
                    }
                    return true;
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    lock.unlock();
                    log.debug("Lock released for document: {}", unid);
                    cleanupLock(unid);
                }
            }
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private <T> void processRemainingDocuments(Map<String, Document> remainingDocs,
                                               DocumentProcessor<T> processor,
                                               List<T> results) throws Exception {
        int maxRetries = 3;
        int retryCount = 0;

        while (!remainingDocs.isEmpty() && retryCount < maxRetries) {
            Map<String, Document> stillRemaining = new HashMap<>();

            for (Map.Entry<String, Document> entry : remainingDocs.entrySet()) {
                if (!tryProcessDocument(entry.getKey(), entry.getValue(), processor, results)) {
                    stillRemaining.put(entry.getKey(), entry.getValue());
                }
            }

            if (stillRemaining.size() == remainingDocs.size()) {
                retryCount++;
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new DocumentProcessingException("Processing interrupted", e);
                }
            }

            remainingDocs = stillRemaining;
        }

        if (!remainingDocs.isEmpty()) {
            log.warn("Could not process documents after retries: {}", remainingDocs);
            throw new DocumentProcessingException("Failed to process documents: " +
                    String.join(", ", remainingDocs.keySet()));
        }
    }

    private void cleanupLock(String unid) {
        ReentrantLock lock = documentLocks.get(unid);
        if (lock != null && !lock.isLocked() && !lock.hasQueuedThreads()) {
            documentLocks.remove(unid);
        }
    }

    @FunctionalInterface
    public interface DocumentProcessor<T> {
        T process(Document document) throws Exception;
    }
}