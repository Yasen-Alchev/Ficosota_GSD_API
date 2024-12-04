package com.ibs.ficosota.domino.ficosota_api;

import com.ibs.session.DominoSessionManager;
import com.ibs.util.DominoConfigurator;
import lombok.extern.slf4j.Slf4j;
import lotus.domino.NotesException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest(classes = FicosotaApiApplication.class)
@TestPropertySource(locations = {
        "classpath:application.properties",
        "classpath:application-secret.properties"
})
public class DominoSessionManagerTest {

    @Value("${domino.password}")
    private String dominoPassword;

    @Value("${domino.notes.dir}")
    private String notesDir;

    private DominoSessionManager sessionManager;

    @BeforeEach
    public void setUp() {
        try {
            // Must call the constructor of DominoConfigurator to initialize the system properties on the project and update the notes.ini file
            new DominoConfigurator(notesDir,"serverName", dominoPassword,"dbName");

            sessionManager = DominoSessionManager.getInstance(dominoPassword);
            assertNotNull(sessionManager, "DominoSessionManager should not be null after initialization.");
        } catch (NotesException e) {
            fail("Failed to initialize DominoSessionManager: " + e.getMessage());
        }
    }

    @Test
    public void testGetSession() {
        try {
            // Retrieve the session
            assertNotNull(sessionManager.getSession(), "Session should not be null.");
            log.info("Session retrieved successfully: {}", sessionManager.getSession());
        } catch (Exception e) {
            fail("Failed to retrieve session: " + e.getMessage());
        }
    }

    @AfterEach
    public void tearDown() {
        try {
            if(sessionManager != null) {
                sessionManager.cleanup();
                log.info("Session cleaned up successfully.");
            }
        } catch (NotesException e) {
            fail("Failed to clean up DominoSessionManager: " + e.getMessage());
        }
    }

}

