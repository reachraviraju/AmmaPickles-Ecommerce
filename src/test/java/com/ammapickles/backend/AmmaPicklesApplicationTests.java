package com.ammapickles.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "jwt.secret=test-only-jwt-secret-key-with-at-least-32-bytes")
class AmmaPicklesApplicationTests {

	@Test
	void contextLoads() {
	}

}
