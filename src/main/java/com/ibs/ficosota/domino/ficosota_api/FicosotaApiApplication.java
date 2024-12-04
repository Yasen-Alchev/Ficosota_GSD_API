package com.ibs.ficosota.domino.ficosota_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@EnableAspectJAutoProxy
@SpringBootApplication
public class FicosotaApiApplication {
	public static void main(String[] args) {
		SpringApplication.run(FicosotaApiApplication.class, args);
	}
}
