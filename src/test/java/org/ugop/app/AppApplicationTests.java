package org.ugop.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.ai.openai.api-key=test-api-key",
		"jwt.secret-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
		"jwt.expiration-ms=86400000"
})
class AppApplicationTests {

	@Test
	void contextLoads() {
	}

}
