package com.example.springDemoWithRest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SpringDemoWithRestApplicationTests {

	@Test
	void contextLoads() {
		// passes if the whole Spring context (security, JPA, seed data) starts
	}

}
