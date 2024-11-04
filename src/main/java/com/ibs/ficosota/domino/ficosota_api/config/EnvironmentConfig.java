package com.ibs.ficosota.domino.ficosota_api.config;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;


@Configuration
@Component
public class EnvironmentConfig
{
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
        System.out.println("DominoConfig loaded with values:");
        System.out.println("dbName: " + dbName);
        System.out.println("serverName: " + serverName);
        System.out.println("password: " + (password.isEmpty() ? "Empty string" : "Not empty (length: " + password.length() + ")"));
        System.out.println("notesDir: " + notesDir);
        System.out.println("notesIni: " + notesIni);
        System.out.println("notesData: " + notesData);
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