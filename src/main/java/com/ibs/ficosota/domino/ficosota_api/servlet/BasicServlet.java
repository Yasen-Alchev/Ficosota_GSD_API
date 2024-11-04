package com.ibs.ficosota.domino.ficosota_api.servlet;
import com.ibs.controller.DominoController;
import com.ibs.dto.DocumentDTO;
import com.ibs.dto.IDocumentDTO;
import com.ibs.model.DominoDocument;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ficosota")
public class BasicServlet {

    private static final Logger logger = LoggerFactory.getLogger(BasicServlet.class);

    private final DominoController dominoController;

    @Autowired
    public BasicServlet(@Lazy DominoController dominoController) {
        this.dominoController = dominoController;
    }


    @GetMapping("/all")
    public String getAllDocuments() {
        List<Document> documents = dominoController.getAllDocuments();
        Integer size = documents.size();
        return "Hello, World!" + size.toString();

    }

    @GetMapping("/document/{docId}")
    public String getDocument(@PathVariable String docId) throws NotesException {
        System.out.println(docId);
        Document document = dominoController.getDocument(docId);
        if(document != null){
            DocumentDTO dto = new DocumentDTO(document);
            document.recycle();
            return dto.toString();
        }
        return "Document is null.! not found!";

    }


    // general exception handler
    @ControllerAdvice
    public class GlobalExceptionHandler {

        @ExceptionHandler(Exception.class)
        public ResponseEntity<String> handleGeneralException(Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred.");
        }
    }

}


