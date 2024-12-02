package com.ibs.ficosota.domino.ficosota_api.model;

import com.ibs.dto.DocumentDTO;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.util.*;
public class CacheableDocumentDTO implements Serializable {
    private static Logger logger = LoggerFactory.getLogger(CacheableDocumentDTO.class);
    private static final long serialVersionUID = 1L;
    private Map<String, Object> cleanFields;

    private String unid;
    private String form;

    public CacheableDocumentDTO() {
        this.cleanFields = new HashMap<>();
    }

    public static CacheableDocumentDTO fromDocument(Document doc) throws NotesException {
        CacheableDocumentDTO cacheableDto = new CacheableDocumentDTO();
        cacheableDto.unid = doc.getUniversalID();
        cacheableDto.form = doc.getItemValueString("Form");

        for (Object itemObject : doc.getItems()) {
            try {
                lotus.domino.Item item = (lotus.domino.Item) itemObject;
                String itemName = item.getName();
                Object cleanedValue = cleanValue(item.getValues());

                if (cleanedValue != null) {
                    if (itemName.equals("RequestedOn")) {
                        if (cleanedValue instanceof Vector) {
                            Vector<?> dateVector = (Vector<?>) cleanedValue;
                            if (!dateVector.isEmpty()) {
                                cleanedValue = ((lotus.domino.DateTime) dateVector.firstElement()).toJavaDate();
                            }
                        } else if (cleanedValue instanceof lotus.domino.DateTime) {
                            cleanedValue = ((lotus.domino.DateTime) cleanedValue).toJavaDate();
                        }
                    }
                    cacheableDto.cleanFields.put(itemName, cleanedValue);
                }
                item.recycle();
            } catch (Exception e) {
                logger.warn("Error processing item: {}", e.getMessage());
            }
        }

        return cacheableDto;
    }

    public static CacheableDocumentDTO fromDocumentDTO(DocumentDTO originalDto) {
        CacheableDocumentDTO cacheableDto = new CacheableDocumentDTO();
        Map<String, Object> fields = new HashMap<>();

        originalDto.getFields().forEach((key, value) -> {
            try {
                Object cleanedValue = cleanValue(value);
                if (cleanedValue != null) {
                    fields.put(key, cleanedValue);
                }
            } catch (Exception e) {
                logger.warn("Error cleaning field {}: {}", key, e.getMessage());
            }
        });

        cacheableDto.setFields(fields);
        return cacheableDto;
    }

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

    private static Object cleanSingleValue(Object value) {
        if (value == null) {
            return null;
        }

        try {
            // Handle DateTime objects (used in $Modified, $Created etc)
            if (value instanceof lotus.domino.DateTime) {
                try {
                    lotus.domino.DateTime dt = (lotus.domino.DateTime) value;
                    // Just get the string representation directly
                    return dt.toJavaDate(); // or dt.getTimeOnly() or dt.toString() depending on your needs
                } catch (NotesException e) {
                    logger.warn("Error handling DateTime: {}", e.getMessage());
                    return value.toString();
                }
            }

            // Handle Names fields ($UpdatedBy, $Creator etc)
            if (value instanceof lotus.domino.Name) {
                try {
                    return ((lotus.domino.Name) value).getCommon();
                } catch (NotesException e) {
                    logger.warn("Error handling Name: {}", e.getMessage());
                    return value.toString();
                }
            }

            // Safe types
            if (value instanceof String ||
                    value instanceof Number ||
                    value instanceof Boolean) {
                return value;
            }

            // For everything else, use toString
            return value.toString();
        } catch (Exception e) {
            logger.warn("Error cleaning value: {}", e.getMessage());
            return null;
        }
    }

    // Getters and setters
    public String getUnid() {
        return unid;
    }

    public void setUnid(String unid) {
        this.unid = unid;
    }

    public String getForm() {
        return form;
    }

    public void setForm(String form) {
        this.form = form;
    }

    public Map<String, Object> getFields() {
        return cleanFields;
    }

    public void setFields(Map<String, Object> fields) {
        this.cleanFields = fields;
    }
}