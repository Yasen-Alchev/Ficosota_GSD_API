package com.ibs.ficosota.domino.ficosota_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(classes = {}, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(properties = {
		"spring.main.banner-mode=off",
		"spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration"
})
class FicosotaApiApplicationTests {

	@Test
	void contextLoads() {
		// This test method is intentionally empty.
		// It will pass if the application context loads successfully.
	}

}