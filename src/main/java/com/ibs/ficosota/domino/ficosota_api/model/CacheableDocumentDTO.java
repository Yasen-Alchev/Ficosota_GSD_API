package com.ibs.ficosota.domino.ficosota_api.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibs.dto.DocumentDTO;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lotus.domino.Document;
import lotus.domino.NotesException;
import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Data
@NoArgsConstructor
public class CacheableDocumentDTO implements Serializable {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final long serialVersionUID = 1L;
    private Map<String, Object> cleanFields = new HashMap<>();
    private String unid;
    private String form;

    private static final String DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSSZ"; // ISO 8601 format

    // Converts a Domino Document to CacheableDocumentDTO
    public static CacheableDocumentDTO fromDocument(Document doc) throws NotesException {
        CacheableDocumentDTO cacheableDto = new CacheableDocumentDTO();
        cacheableDto.unid = doc.getUniversalID();
        cacheableDto.form = doc.getItemValueString("Form");

        for (Object itemObject : doc.getItems()) {
            try {
                lotus.domino.Item item = (lotus.domino.Item) itemObject;
                String itemName = item.getName();
                Object cleanedValue = cleanValue(item.getValues());

                // Handle specific field cleanups, for instance RequestedOn and similar fields
                if (cleanedValue != null && (itemName.equals("RequestedOn") || itemName.equals("ERD") || itemName.equals("$Revisions"))) {
                    cleanedValue = parseDateString(cleanedValue);
                }

                // Handle 'Log' field which has a specific format
                if ("Log".equals(itemName) && cleanedValue instanceof String) {
                    cleanedValue = parseLogEntry((String) cleanedValue);
                }

                // Parse specific fields like JSON strings
                if (cleanedValue instanceof String) {
                    cleanedValue = parseJsonString((String) cleanedValue);  // Parse JSON strings like 'SelectedColumns'
                }

                if (cleanedValue != null) {
                    cacheableDto.cleanFields.put(itemName, cleanedValue);
                }
                item.recycle();
            } catch (Exception e) {
                log.warn("Error processing item: {}. Message: {}", itemObject, e.getMessage());
            }
        }

        return cacheableDto;
    }

    // Converts a DocumentDTO to CacheableDocumentDTO
    public static CacheableDocumentDTO fromDocumentDTO(DocumentDTO originalDto) {
        CacheableDocumentDTO cacheableDto = new CacheableDocumentDTO();
        Map<String, Object> fields = new HashMap<>();

        originalDto.getFields().forEach((key, value) -> {
            try {
                Object cleanedValue = cleanValue(value);

                // Handle specific field cleanups, for instance RequestedOn and similar fields
                if (cleanedValue != null && (key.equals("RequestedOn") || key.equals("ERD") || key.equals("$Revisions"))) {
                    cleanedValue = parseDateString(cleanedValue);
                }

                // Handle 'Log' field
                if ("Log".equals(key) && cleanedValue instanceof String) {
                    cleanedValue = parseLogEntry((String) cleanedValue);
                }

                // Parse specific fields like JSON strings
                if (cleanedValue instanceof String) {
                    cleanedValue = parseJsonString((String) cleanedValue);  // Parse JSON strings like 'SelectedColumns'
                }

                if (cleanedValue != null) {
                    fields.put(key, cleanedValue);
                }
            } catch (Exception e) {
                log.warn("Error cleaning field {}: {}", key, e.getMessage());
            }
        });

        cacheableDto.setCleanFields(fields);
        return cacheableDto;
    }

    // Parses date strings into Date objects for fields like RequestedOn, ERD, and $Revisions
    private static Object parseDateString(Object value) {
        if (value instanceof String) {
            String dateStr = (String) value;
            // Remove time zone suffix (e.g., " ZE2")
            if (dateStr.endsWith(" ZE2")) {
                dateStr = dateStr.substring(0, dateStr.length() - 5).trim();
            }

            try {
                // Try parsing ISO 8601 first
                SimpleDateFormat iso8601Format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
                return iso8601Format.parse(dateStr);
            } catch (ParseException e) {
                // Fallback to European format
                try {
                    SimpleDateFormat customFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");
                    return customFormat.parse(dateStr);
                } catch (ParseException ex) {
                    log.warn("Error parsing date '{}'. Message: {}", dateStr, ex.getMessage());
                    return value;  // Return as-is if parsing fails
                }
            }
        }
        return value;  // Return as-is if not a string
    }

    private static Object parseJsonString(String jsonString) {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            return jsonString;  // Return the string as-is if it's empty or null
        }

        // Check if the string looks like a valid JSON object or array
        if (jsonString.trim().startsWith("{") || jsonString.trim().startsWith("[")) {
            try {
                JsonNode jsonNode = objectMapper.readTree(jsonString);
                if (jsonNode.isObject()) {
                    return objectMapper.convertValue(jsonNode, Map.class);  // Deserialize into Map
                } else if (jsonNode.isArray()) {
                    return objectMapper.convertValue(jsonNode, List.class);  // Deserialize into List
                }
            } catch (Exception e) {
                log.warn("Error parsing JSON string: '{}'. Message: {}", jsonString, e.getMessage());
            }
        }
        // Return the original string if it's not a valid JSON
        return jsonString;
    }


    // Parse the Log field which has structured log entries separated by '^'
    private static List<Map<String, String>> parseLogEntry(String log) {
        List<Map<String, String>> logEntries = new ArrayList<>();
        if (log != null && !log.isEmpty()) {
            String[] entries = log.split(";");
            for (String entry : entries) {
                String[] parts = entry.split("\\^");
                if (parts.length == 3) {
                    Map<String, String> logEntry = new HashMap<>();
                    logEntry.put("action", parts[0].trim());
                    logEntry.put("user", parts[1].trim());
                    logEntry.put("timestamp", parts[2].trim());
                    logEntries.add(logEntry);
                }
            }
        }
        return logEntries; // Return the parsed list of log entries
    }

    // General value cleaning logic that handles different types of data
    private static Object cleanValue(Object value) {
        if (value == null) {
            return null;
        }

        // Handle Vector/ArrayList
        if (value instanceof Vector<?> || value instanceof ArrayList<?>) {
            List<Object> cleanList = new ArrayList<>();
            Collection<?> collection = (Collection<?>) value;

            for (Object item : collection) {
                Object cleaned = cleanSingleValue(item);
                if (cleaned != null) {
                    cleanList.add(cleaned);
                }
            }

            // If the clean list contains only one element, return that element
            if (cleanList.size() == 1) {
                return cleanList.get(0);
            } else {
                return cleanList.isEmpty() ? null : cleanList;
            }
        }

        return cleanSingleValue(value);
    }

    // Handles individual values and ensures proper conversion of Domino-specific data types
    private static Object cleanSingleValue(Object value) {
        if (value == null) {
            return null;
        }

        try {
            // Handle DateTime objects (used in $Modified, $Created etc)
            if (value instanceof lotus.domino.DateTime) {
                lotus.domino.DateTime dt = (lotus.domino.DateTime) value;
                if (dt != null) {
                    return dt.toJavaDate();  // Convert to Java Date
                } else {
                    log.warn("Received null DateTime value");
                    return null;
                }
            }

            // Handle Name fields ($UpdatedBy, $Creator, etc.)
            if (value instanceof lotus.domino.Name) {
                lotus.domino.Name name = (lotus.domino.Name) value;
                if (name != null) {
                    return name.getCommon();  // Get common name representation
                } else {
                    log.warn("Received null Name object");
                    return null;
                }
            }

            // Handle other safe types like String, Number, Boolean, etc.
            if (value instanceof String || value instanceof Number || value instanceof Boolean) {
                return value;
            }

            // Handle other Domino types (e.g., RichText items, etc.) - fall back to toString
            return value.toString();
        } catch (Exception e) {
            log.warn("Error cleaning value of type {}: {}. Message: {}", value.getClass(), value, e.getMessage());
            return null;
        }
    }
}
