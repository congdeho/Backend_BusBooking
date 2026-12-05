package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.service.impl.AuthServiceImpl;
import com.example.busbookingmanagement.domain.model.Role;
import com.example.busbookingmanagement.domain.model.User;
import com.example.busbookingmanagement.infrastructure.persistence.repository.RoleRepository;
import com.example.busbookingmanagement.infrastructure.persistence.repository.UserRepository;
import com.example.busbookingmanagement.infrastructure.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GoogleAuthenticationTest {
    private final RestTemplate google = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(google).build();
    private final UserRepository users = mock(UserRepository.class);
    private final JwtUtil jwt = mock(JwtUtil.class);
    private final AuthServiceImpl auth = new AuthServiceImpl(users, mock(RoleRepository.class),
            mock(PasswordEncoder.class), jwt, google);

    GoogleAuthenticationTest() {
        ReflectionTestUtils.setField(auth, "googleClientId", "demo-client");
    }

    @Test
    void matchingVerifiedIdentityGetsBusBookingSession() {
        String email = "customer@example.test";
        User user = User.builder().userId(7L).email(email).fullName("Demo").status(User.Status.ACTIVE)
                .role(Role.builder().roleName("CUSTOMER").build()).build();
        when(users.findByEmail(email)).thenReturn(Optional.of(user));
        when(jwt.generateToken(7L, "Demo", email, "CUSTOMER")).thenReturn("demo-session");
        respond("demo-client");

        var response = auth.authenticateGoogle("test-id-token");

        assertThat(response.getUserId()).isEqualTo(7L);
        assertThat(response.getToken()).isEqualTo("demo-session");
        server.verify();
    }

    @Test
    void wrongGoogleAudienceDoesNotCreateLocalSession() {
        respond("other-client");
        assertThatThrownBy(() -> auth.authenticateGoogle("test-id-token"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Invalid audience");
        verifyNoInteractions(users, jwt);
    }

    private void respond(String audience) {
        server.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=test-id-token"))
                .andRespond(withSuccess("""
                    {"aud":"%s","iss":"https://accounts.google.com","exp":%d,
                     "email":"customer@example.test","email_verified":"true","name":"Demo"}
                    """.formatted(audience, Instant.now().plusSeconds(60).getEpochSecond()), MediaType.APPLICATION_JSON));
    }
}
