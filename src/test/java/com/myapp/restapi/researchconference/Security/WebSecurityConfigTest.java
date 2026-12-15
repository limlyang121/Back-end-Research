package com.myapp.restapi.researchconference.Security;

import com.myapp.restapi.researchconference.Restservice.Google.GoogleDriveService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Checks which role can reach which endpoint.
 * "Reaches the controller" means Spring Security let the request through; what the controller
 * then does (it has no real database in tests) does not matter here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityConfigTest {

    private static final List<String> ALL_ROLES = List.of("ADMIN", "AUTHOR", "REVIEWER", "CONFERENCE");

    @Autowired
    private MockMvc mvc;

    @MockBean
    private GoogleDriveService googleDriveService;

    @ParameterizedTest(name = "{0} {1} -> allowed for {2}")
    @CsvSource({
            // method, path,                    roles that may reach it
            "GET,    /api/users,                ADMIN",
            "GET,    /api/TotalUsers,           ADMIN",
            "POST,   /api/reset/password,       ADMIN",
            "POST,   /api/roles,                ADMIN",
            "PUT,    /api/roles/AUTHOR,         ADMIN",
            "DELETE, /api/roles/AUTHOR,         ADMIN",
            "GET,    /api/roles,                ADMIN AUTHOR REVIEWER CONFERENCE",
            "GET,    /api/papers,               AUTHOR REVIEWER CONFERENCE",
            "GET,    /api/bids/accepted,        REVIEWER CONFERENCE",
            "GET,    /api/reviews/myReviews,    AUTHOR REVIEWER CONFERENCE",
            "POST,   /api/blacklist,            REVIEWER",
            "GET,    /api/profile,              ADMIN AUTHOR REVIEWER CONFERENCE",
            "DELETE, /api/users/10,             ADMIN",
            "GET,    /api/publish/papers/final, CONFERENCE",
            "PATCH,  /api/publish/ready/1,      CONFERENCE",
            "PATCH,  /api/publish/accept/1,     CONFERENCE",
            "PATCH,  /api/publish/reject/1,     CONFERENCE",
            "POST,   /api/reviews,              REVIEWER",
            "PUT,    /api/reviews,              REVIEWER",
            "GET,    /api/reviews/ready/1,      CONFERENCE",
            "GET,    /api/reviews/1/show,       AUTHOR REVIEWER CONFERENCE",
            "PATCH,  /api/bids/accept/1,        CONFERENCE",
            "PATCH,  /api/bids/reject/1,        CONFERENCE",
            "PATCH,  /api/bids/cancel/1,        CONFERENCE",
            "DELETE, /api/bids/1,               REVIEWER CONFERENCE",
            "POST,   /api/bids,                 REVIEWER CONFERENCE",
            "PUT,    /api/papers/1,             AUTHOR",
            "GET,    /api/papers/1,             AUTHOR REVIEWER CONFERENCE",
            "GET,    /api/papers/1/review,      CONFERENCE",
    })
    void onlyAllowedRolesReachEndpoint(String method, String path, String allowedRoles) {
        List<String> allowed = Arrays.asList(allowedRoles.split(" "));
        for (String role : ALL_ROLES) {
            boolean reached = reachesController(requestFor(method, path).with(user("test").authorities(new SimpleGrantedAuthority(role))));
            assertThat(reached)
                    .as("%s %s as %s", method, path, role)
                    .isEqualTo(allowed.contains(role));
        }
    }

    @Test
    void anonymousUserIsBlockedFromProtectedEndpoints() {
        assertThat(reachesController(requestFor("GET", "/api/profile"))).isFalse();
        assertThat(reachesController(requestFor("POST", "/api/reset/password"))).isFalse();
    }

    @Test
    void anonymousUserCanReachLogin() {
        assertThat(reachesController(requestFor("POST", "/api/auth/login"))).isTrue();
    }

    private MockHttpServletRequestBuilder requestFor(String method, String path) {
        return request(HttpMethod.valueOf(method), path)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}");
    }

    private boolean reachesController(MockHttpServletRequestBuilder request) {
        try {
            MvcResult result = mvc.perform(request).andReturn();
            return result.getHandler() != null;
        } catch (Exception e) {
            // Security let it through and the controller failed (no real data in tests)
            return true;
        }
    }
}
