package com.ibs.ficosota.domino.ficosota_api;

import org.example.util.PromptUtils;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class DominoPluginConfig
{
    private static final Logger logger = LoggerFactory.getLogger(DominoPluginConfig.class);

    @Value("${domino.db.name}")
    private String dbName;

    @Value("${domino.server.name}")
    private String serverName;

    @Value("${domino.password:#{null}}")
    private String password;

    @Value("${domino.notes.dir}")
    private String notesDir;

    @Value("${domino.notes.ini}")
    private String notesIni;

    @Value("${domino.notes.data}")
    private String notesData;

    @PostConstruct
    public void logConfig() {
        logger.info("DominoConfig loaded with values:");
        logger.info("dbName: {}", dbName);
        logger.info("serverName: {}", serverName);
        logger.info("password: {}", password.isEmpty() ? "Empty string" : "Not empty (length: " + password.length() + ")");
        logger.info("notesDir: {}", notesDir);
        logger.info("notesIni: {}", notesIni);
        logger.info("notesData: {}", notesData);
    }

    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    public String getServerName() {
        return serverName;
    }

    public void setServerName(String serverName) {
        this.serverName = serverName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNotesDir() {
        return notesDir;
    }

    public void setNotesDir(String notesDir) {
        this.notesDir = notesDir;
    }

    public String getNotesIni() {
        return notesIni;
    }

    public void setNotesIni(String notesIni) {
        this.notesIni = notesIni;
    }

    public String getNotesData() {
        return notesData;
    }

    public void setNotesData(String notesData) {
        this.notesData = notesData;
    }
}