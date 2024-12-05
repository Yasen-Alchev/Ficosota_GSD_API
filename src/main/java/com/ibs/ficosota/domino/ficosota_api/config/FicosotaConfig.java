package com.ibs.ficosota.domino.ficosota_api.config;

import com.ibs.controller.DominoController;
import com.ibs.dao.DominoDAO;
import com.ibs.exception.DominoException;
import com.ibs.service.DominoService;
import com.ibs.session.DominoSessionManager;
import com.ibs.util.DominoConfigurator;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import lotus.domino.Session;
import lotus.domino.NotesException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Scope;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.context.annotation.ScopedProxyMode;

import java.io.IOException;
import java.security.InvalidParameterException;

@Slf4j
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
            log.info("Initializing DominoConfigurator");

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
    @Scope("prototype")
    public DominoSessionManager dominoSessionManager(EnvironmentConfig envConfig) throws NotesException {
        String password = envConfig.getPassword();
        if (password == null || password.isBlank()) {
            throw new InvalidParameterException("Password is empty!");
        }
        return new DominoSessionManager(password);
    }

    @Bean
    @Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
    public DominoService dominoService(DominoSessionManager dominoSessionManager, EnvironmentConfig envConfig) throws NotesException, DominoException {
        Session session = dominoSessionManager.getSession();
        return new DominoService(new DominoDAO(session, envConfig.getServerName(), envConfig.getDbName()));
    }

    @Bean
    @DependsOn("dominoConfigurator")
    public DominoController dominoController(DominoService dominoService) {
        log.info("Creating DominoController...");
        return new DominoController(dominoService);
    }

    @PreDestroy
    public void cleanup() {
        if (dominoSessionManager != null) {
            try {
                dominoSessionManager.cleanup();
                log.info("Cleaned up DominoSessionManager.");
            } catch (NotesException e) {
                log.error("Failed to cleanup DominoSessionManager: {}", e.getMessage());
            }
        }
        if (dominoConfigurator != null) {
            try {
                dominoConfigurator.cleanup();
                log.info("Cleaned up DominoConfigurator.");
            } catch (NotesException e) {
                log.error("Failed to cleanup DominoConfigurator: {}", e.getMessage());
            }
        }
    }
}

