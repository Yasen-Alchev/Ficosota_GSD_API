package com.ibs.ficosota.domino.ficosota_api.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;

public class DominoDocumentSerializer {

    public static String serializeToJson(Map<String, Object> dominoDocument) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.writeValueAsString(dominoDocument);
    }
}
