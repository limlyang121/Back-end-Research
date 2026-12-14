package com.myapp.restapi.researchconference.Util;

import com.myapp.restapi.researchconference.entity.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** JwtUtil signs tokens and GetDataFromJWT reads them, so both must use the same key. */
class JwtRoundTripTest {

    private static final String KEY = "dGVzdC1vbmx5LWp3dC1zZWNyZXQtbm90LXVzZWQtaW4tcHJvZHVjdGlvbi0xMjM0NTY3ODk=";

    @Test
    void userIdInTokenFromJwtUtilIsReadByGetDataFromJWT() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "SECRET_KEY", KEY);
        GetDataFromJWT getDataFromJWT = new GetDataFromJWT();
        ReflectionTestUtils.setField(getDataFromJWT, "SECRET_KEY", KEY);

        String token = jwtUtil.generateToken(
                new CustomUserDetails(42, "someone", "x", List.of(new SimpleGrantedAuthority("AUTHOR"))));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        assertThat(getDataFromJWT.getID(request)).isEqualTo(42);
    }
}
