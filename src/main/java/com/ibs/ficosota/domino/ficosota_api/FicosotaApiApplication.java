package com.ibs.ficosota.domino.ficosota_api;

import jakarta.annotation.PreDestroy;
import lotus.domino.Document;
import lotus.domino.NotesException;
import org.example.controller.DominoController;
import org.example.exception.DominoException;
import org.example.util.DominoConfigurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@SpringBootApplication
public class FicosotaApiApplication {

	private static final Logger logger = LoggerFactory.getLogger(FicosotaApiApplication.class);
	private DominoConfigurator dominoConfigurator;



	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(FicosotaApiApplication.class, args);

		try {
			DominoController dominoController = context.getBean(DominoController.class);
			List<Document> documents = dominoController.getAllDocuments();
			System.out.println("We found: " + documents.size() + " documents in the database!");
		} catch (Exception e) {
			logger.error("Error while retrieving documents", e);
		} finally {
			context.close();
		}
	}

	@Bean
	public DominoController dominoController(DominoPluginConfig config) throws IOException, DominoException, NotesException {
		logger.info("Initializing DominoController");

		System.setProperty("NotesINI", config.getNotesIni());
		System.setProperty("java.library.path", config.getNotesDir());

		updateNotesIni(config.getNotesIni(), config.getNotesDir(), config.getNotesData());

		dominoConfigurator = new DominoConfigurator(
				config.getNotesDir(),
				config.getServerName(),
				config.getPassword(),
				config.getDbName()
		);

		return dominoConfigurator.createController();
	}

	// This function makes sure that the notes.ini file is always having the correct values for NotesProgram(the DLL folder as named for this project) and Directory which is inside the NotesProgram
	private static void updateNotesIni(String notesIniPath, String notesProgramPath, String dataDirPath) throws IOException {
		Path notesIni = Paths.get(notesIniPath);
		String content = new String(Files.readAllBytes(notesIni));

		// Replace NotesProgram and Directory lines with new paths (escaping backslashes)
		content = content.replaceAll("NotesProgram=.*", "NotesProgram=" + notesProgramPath.replace("\\", "\\\\"));
		content = content.replaceAll("Directory=.*", "Directory=" + dataDirPath.replace("\\", "\\\\"));

		Files.write(notesIni, content.getBytes());
	}

	@PreDestroy
	public void cleanup() {
		if (dominoConfigurator != null) {
			try {
				dominoConfigurator.cleanup();
			} catch (NotesException e) {
				logger.error("Failed to cleanup: " + e.getMessage(), e);
			}
		}
	}


}
