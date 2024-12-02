package com.ibs.ficosota.domino.ficosota_api.config;

import com.ibs.controller.DominoController;
import com.ibs.dao.DominoDAO;
import com.ibs.exception.DominoException;
import com.ibs.ficosota.domino.ficosota_api.factory.DominoSessionManagerFactory;
import com.ibs.service.DominoService;
import com.ibs.session.DominoSessionManager;
import com.ibs.util.DominoConfigurator;
import jakarta.annotation.PreDestroy;
import lotus.domino.Database;
import lotus.domino.NotesThread;
import lotus.domino.Session;
import lotus.domino.NotesException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import java.io.IOException;
import java.security.InvalidParameterException;


@Configuration
public class FicosotaConfig {

    private DominoConfigurator dominoConfigurator;
    private DominoSessionManager dominoSessionManager;

    @Bean
    public EnvironmentConfig environmentConfig() {
        return new EnvironmentConfig();
    }

    @Bean
    public DominoConfigurator dominoConfigurator(EnvironmentConfig envConfig) throws DominoException, IOException {
        if (dominoConfigurator == null) {
            System.out.println("Initializing DominoConfigurator");

            System.setProperty("NotesINI", envConfig.getNotesIni());
            System.setProperty("java.library.path", envConfig.getNotesDir());

            String password = envConfig.getPassword();
            if (password == null || password.isBlank()) {
                throw new InvalidParameterException("Password is empty!");
            }

            dominoConfigurator = new DominoConfigurator(
                    envConfig.getNotesDir(),
                    envConfig.getServerName(),
                    password,
                    envConfig.getDbName()
            );
        }
        return dominoConfigurator;
    }

    @Bean
    public DominoSessionManager dominoSessionManager(EnvironmentConfig envConfig) throws NotesException {
        String password = envConfig.getPassword();
        if (password == null || password.isBlank()) {
            throw new InvalidParameterException("Password is empty!");
        }

        DominoSessionManagerFactory factory = new DominoSessionManagerFactory(password);
        dominoSessionManager = factory.create();

        return dominoSessionManager;
    }

    @Bean
    public DominoService dominoService(DominoSessionManager dominoSessionManager, EnvironmentConfig envConfig) throws NotesException, DominoException {
        Session session = dominoSessionManager.getSession();
        return new DominoService(new DominoDAO(session, envConfig.getServerName(), envConfig.getDbName()));
    }

    @Bean
    @DependsOn("dominoConfigurator")
    public DominoController dominoController(DominoService dominoService) {
        System.out.println("Creating DominoController...");
        return new DominoController(dominoService);
    }

    @PreDestroy
    public void cleanup() {
        if (dominoSessionManager != null) {
            try {
                dominoSessionManager.cleanup();
                System.out.println("Cleaned up DominoSessionManager.");
            } catch (NotesException e) {
                System.err.println("Failed to cleanup: " + e.getMessage());
            }
        }
        if (dominoConfigurator != null) {
            try {
                dominoConfigurator.cleanup();
                System.out.println("Cleaned up DominoConfigurator.");
            } catch (NotesException e) {
                System.err.println("Failed to cleanup: " + e.getMessage());
            }
        }
    }
}

