package com.example.careercopilot;

import com.example.careercopilot.auth.EmailCodeSender;
import com.example.careercopilot.auth.EmailDeliveryException;
import com.example.careercopilot.auth.AuthAccount;
import com.example.careercopilot.auth.AuthAccountRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/sql/cleanup-contract-test.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class AuthContractTest {

    private static final String SESSION_COOKIE = "CAREER_SESSION";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthAccountRepository accountRepository;

    @MockBean
    private EmailCodeSender emailCodeSender;

    private final Map<String, String> deliveredCodes = new ConcurrentHashMap<>();

    @BeforeEach
    void captureDeliveredCodes() {
        deliveredCodes.clear();
        reset(emailCodeSender);
        doAnswer(invocation -> {
            deliveredCodes.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(emailCodeSender).send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void emailDeliveryFailureReturnsBadGatewayWithoutUsableCode() throws Exception {
        doThrow(new EmailDeliveryException("provider unavailable"))
            .when(emailCodeSender).send(eq("delivery-failure@example.com"), org.mockito.ArgumentMatchers.anyString());

        mockMvc.perform(post("/api/auth/email-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "delivery-failure@example.com"
                    }
                    """))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.message", is("Verification email could not be sent")));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "delivery-failure@example.com",
                      "code": "123456"
                    }
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void emailCodeLoginCreatesUserAndHttpOnlySessionCookie() throws Exception {
        requestCode("alice@example.com");
        String code = deliveredCodes.get("alice@example.com");
        assertNotNull(code);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "alice@example.com",
                      "code": "%s"
                    }
                    """.formatted(code)))
            .andExpect(status().isOk())
            .andExpect(cookie().exists(SESSION_COOKIE))
            .andExpect(cookie().httpOnly(SESSION_COOKIE, true))
            .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")))
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.userId", notNullValue()))
            .andExpect(jsonPath("$.data.nickname", is("alice")))
            .andExpect(jsonPath("$.data.token").doesNotExist());
    }

    @Test
    void csrfBootstrapReturnsTokenAndCookie() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
            .andExpect(status().isOk())
            .andExpect(cookie().exists("XSRF-TOKEN"))
            .andExpect(jsonPath("$.data.token", notNullValue()));
    }

    @Test
    void authenticatedMutationWithoutCsrfTokenIsAllowedForV1Api() throws Exception {
        Cookie sessionCookie = emailLogin("csrf-check@example.com");

        mockMvc.perform(post("/api/auth/logout").cookie(sessionCookie))
            .andExpect(status().isOk());
    }

    @Test
    void inactiveAccountCannotCreateANewSession() throws Exception {
        emailLogin("disabled@example.com");
        AuthAccount account = accountRepository.findByEmail("disabled@example.com").orElseThrow();
        account.setStatus("DISABLED");
        accountRepository.save(account);

        requestCode("disabled@example.com");
        String code = deliveredCodes.get("disabled@example.com");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "disabled@example.com",
                      "code": "%s"
                    }
                    """.formatted(code)))
            .andExpect(status().isUnauthorized())
            .andExpect(cookie().doesNotExist(SESSION_COOKIE));
    }

    @Test
    void emailCodeRequestIsRateLimitedByEmailCooldown() throws Exception {
        requestCode("bob@example.com");

        mockMvc.perform(post("/api/auth/email-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "bob@example.com"
                    }
                    """))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code", is(429)));
    }

    @Test
    void loginRejectsWrongCodeAndLocksAfterRepeatedFailures() throws Exception {
        requestCode("carol@example.com");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                          "email": "carol@example.com",
                          "code": "000000"
                        }
                        """))
                .andExpect(status().isUnauthorized());
        }

        String correctCode = deliveredCodes.get("carol@example.com");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "carol@example.com",
                      "code": "%s"
                    }
                    """.formatted(correctCode)))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code", is(429)));
    }

    @Test
    void meRequiresValidSessionCookieAndLogoutRevokesIt() throws Exception {
        Cookie sessionCookie = emailLogin("dave@example.com");

        mockMvc.perform(get("/api/auth/me").cookie(sessionCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.nickname", is("dave")));

        mockMvc.perform(withCsrf(post("/api/auth/logout").cookie(sessionCookie)))
            .andExpect(status().isOk())
            .andExpect(cookie().maxAge(SESSION_COOKIE, 0));

        mockMvc.perform(get("/api/auth/me").cookie(sessionCookie))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void demoPasswordLoginIsNotAvailable() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": "demo",
                      "password": "demo12345"
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    private void requestCode(String email) throws Exception {
        mockMvc.perform(post("/api/auth/email-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "%s"
                    }
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.cooldownSeconds", is(60)))
            .andExpect(jsonPath("$.data.expiresInSeconds", is(600)));
    }

    private Cookie emailLogin(String email) throws Exception {
        requestCode(email);
        String code = deliveredCodes.get(email);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "%s",
                      "code": "%s"
                    }
                    """.formatted(email, code)))
            .andExpect(status().isOk())
            .andReturn();

        Cookie cookie = result.getResponse().getCookie(SESSION_COOKIE);
        assertNotNull(cookie);
        return cookie;
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) throws Exception {
        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
            .andExpect(status().isOk())
            .andReturn();
        Cookie csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(csrfCookie);
        return request.cookie(csrfCookie).header("X-XSRF-TOKEN", csrfCookie.getValue());
    }
}
