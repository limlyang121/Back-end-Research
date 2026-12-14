package com.myapp.restapi.researchconference;

import com.myapp.restapi.researchconference.Restservice.Google.GoogleDriveService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ResearchconferenceApplicationTests {

	// Replaced with a mock so tests don't need the Google service-account key
	@MockBean
	private GoogleDriveService googleDriveService;

	@Test
	void contextLoads() {
	}

}
