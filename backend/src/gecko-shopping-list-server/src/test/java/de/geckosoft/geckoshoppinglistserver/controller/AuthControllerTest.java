package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.entity.User;
import de.geckosoft.geckoshoppinglistserver.exception.ApiExceptionHandler;
import de.geckosoft.geckoshoppinglistserver.exception.EmailAlreadyRegisteredException;
import de.geckosoft.geckoshoppinglistserver.exception.InvalidCredentialsException;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.security.SecurityConfig;
import de.geckosoft.geckoshoppinglistserver.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void registerReturns201ForValidRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                            "displayName": "Mike",
                            "email": "mike@example.com",
                            "password": "password123"
                            }
                        """))
                .andExpect(status().isCreated());
        verify(userService).register(
                "Mike",
                "mike@example.com",
                "password123");
    }

    @Test
    void registerReturns400ForInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                            "displayName": "Mike",
                            "email": "thats-not an-email",
                            "password": "password123"
                            }
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void registerReturns409WhenEmailAlreadyExists() throws Exception {
        doThrow(new EmailAlreadyRegisteredException("Email already exists"))
                .when(userService).register("Mike", "mike@example.com", "password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                            "displayName": "Mike",
                            "email": "mike@example.com",
                            "password": "password123"
                            }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Email already exists"));
    }

    @Test
    void registerReturns400WhenPasswordIsTooLong() throws Exception {
        String longPassword = "ä".repeat(37);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                    {
                                    "displayName": "Mike",
                                    "email": "mike@example.com",
                                    "password": "%s"
                                    }
                                """.formatted(longPassword)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

    @Test
    void loginWithValidCredentialsReturns200AndAccessToken() throws Exception {
        Instant testInstant = Instant.now();

        UUID userId = UUID.randomUUID();

        when(jwtService.createToken(userId)).thenReturn("mocked-jwt-token");
        when(userService.login("mike@testi.org", "password123"))
                .thenReturn(new User(userId, "Mike", "mike@testi.org", "encodedPassword123", testInstant));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                    {
                                    "email": "mike@testi.org",
                                    "password": "password123"
                                    }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mocked-jwt-token"));
        verify(userService).login("mike@testi.org", "password123");
    }

    @Test
    void loginWithInvalidCredentialsReturns401() throws Exception {
        when(userService.login("mike@testi.org", "password12"))
                .thenThrow(new InvalidCredentialsException("Invalid email or password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                    {
                                    "email": "mike@testi.org",
                                    "password": "password12"
                                    }
                                """))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginReturns400WhenPasswordIsTooLong() throws Exception {
        // 37 Zeichen entsprechen 74 UTF-8-Bytes
        String longPassword = "ä".repeat(37);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "mike@testi.org",
                              "password": "%s"
                            }
                            """.formatted(longPassword)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService, jwtService);
    }
}