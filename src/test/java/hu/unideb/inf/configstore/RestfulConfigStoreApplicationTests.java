package hu.unideb.inf.configstore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Docker Compose support is skipped in tests by default; enable it so the test gets the Postgres from compose.yaml.
@SpringBootTest(properties = "spring.docker.compose.skip.in-tests=false")
class RestfulConfigStoreApplicationTests {

	@Test
	void contextLoads() {
	}

}
