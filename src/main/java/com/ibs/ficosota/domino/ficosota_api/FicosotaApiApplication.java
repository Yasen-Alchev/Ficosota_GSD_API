package com.ibs.ficosota.domino.ficosota_api;

import com.ibs.ficosota.domino.ficosota_api.config.EnvironmentConfig;
import jakarta.annotation.PreDestroy;
import lotus.domino.NotesException;
import com.ibs.controller.DominoController;
import com.ibs.exception.DominoException;
import com.ibs.util.DominoConfigurator;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Scope;

import java.io.IOException;
import java.security.InvalidParameterException;
import java.util.Arrays;

@SpringBootApplication
public class FicosotaApiApplication {

	private DominoConfigurator dominoConfigurator;

	public static void main(String[] args) {
		SpringApplication.run(FicosotaApiApplication.class, args);
//		ConfigurableApplicationContext context = SpringApplication.run(FicosotaApiApplication.class, args);
//
//		try {
//			DominoController dominoController = context.getBean(DominoController.class);
//			List<Document> documents = dominoController.getAllDocuments();
//			System.out.println("We found: " + documents.size() + " documents in the database!");
//		} catch (Exception e) {
//			System.err.println("Error while retrieving documents. " + e.getMessage());
//		} finally {
//			context.close();
//		}
	}

//	@Bean
//	@Scope("singleton") // Ensure only one instance is created
//	public DominoConfigurator dominoConfigurator(EnvironmentConfig envConfig) throws DominoException, IOException {
//		if (dominoConfigurator == null) {
//			System.out.println("Initializing DominoConfigurator");
//			System.setProperty("NotesINI", envConfig.getNotesIni());
//			System.setProperty("java.library.path", envConfig.getNotesDir());
//
//			String password = envConfig.getPassword();
//			if (password == null || password.isBlank()) {
//				throw new InvalidParameterException("Password is empty!");
//			}
//
//			// Instantiate the DominoConfigurator
//			dominoConfigurator = new DominoConfigurator(
//					envConfig.getNotesDir(),
//					envConfig.getServerName(),
//					password,
//					envConfig.getDbName()
//			);
//		}
//		return dominoConfigurator;
//	}

//	@Bean
//	@DependsOn("dominoConfigurator") // Ensure this bean is created after DominoConfigurator
//	public DominoController dominoController(DominoConfigurator configurator) throws NotesException, DominoException {
//		return configurator.createController();
//	}

//	@Bean
//	public CommandLineRunner commandLineRunner(ApplicationContext ctx) {
//		return args -> {
//			String[] beanNames = ctx.getBeanDefinitionNames();
//			Arrays.sort(beanNames);
//			for (String beanName : beanNames) {
//				System.out.println(beanName);
//			}
//		};
//	}


	@PreDestroy
	public void cleanup() {
		if (dominoConfigurator != null) {
			try {
				dominoConfigurator.cleanup();
			} catch (NotesException e) {
				System.err.println("Failed to cleanup: " + e.getMessage());
			}
		}
	}


}
