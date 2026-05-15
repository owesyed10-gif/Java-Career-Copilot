package com.example.careercopilot;

import com.example.careercopilot.auth.EmailCodeSender;
import com.example.careercopilot.knowledge.embedding.EmbeddingService;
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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(scripts = "/sql/seed-contract-test.sql")
@Sql(scripts = "/sql/cleanup-contract-test.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ApiContractTest {

    private static final String SESSION_COOKIE = "CAREER_SESSION";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailCodeSender emailCodeSender;

    @MockBean
    private EmbeddingService embeddingService;

    private final Map<String, String> deliveredCodes = new ConcurrentHashMap<>();

    @BeforeEach
    void captureDeliveredCodes() {
        deliveredCodes.clear();
        reset(emailCodeSender);
        when(embeddingService.embed(org.mockito.ArgumentMatchers.anyString()))
            .thenReturn(java.util.Collections.nCopies(1536, 0.1F));
        doAnswer(invocation -> {
            deliveredCodes.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(emailCodeSender).send(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void loginReturnsCookieSession() throws Exception {
        requestCode("contract-login@example.com");
        String code = deliveredCodes.get("contract-login@example.com");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "contract-login@example.com",
                      "code": "%s"
                    }
                    """.formatted(code)))
            .andExpect(status().isOk())
            .andExpect(cookie().exists(SESSION_COOKIE))
            .andExpect(cookie().httpOnly(SESSION_COOKIE, true))
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.nickname", is("contract-login")))
            .andExpect(jsonPath("$.data.token").doesNotExist());
    }

    @Test
    void retrievalTestReturnsTopKKnowledgeChunks() throws Exception {
        Cookie session = authenticatedSession("retrieval-user");

        mockMvc.perform(withCsrf(post("/api/knowledge/retrieval-test")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "query": "Redis cache penetration",
                      "category": "Redis",
                      "topK": 5
                    }
                    """)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.message", is("ok")))
            .andExpect(jsonPath("$.data.query", is("Redis cache penetration")))
            .andExpect(jsonPath("$.data.results").isArray());

        mockMvc.perform(get("/api/knowledge/documents/10/chunks").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].chunkIndex", is(1)))
            .andExpect(jsonPath("$.data[0].contentPreview").isString())
            .andExpect(jsonPath("$.data[0].difficulty", is("middle")));
    }

    @Test
    void interviewFlowCreatesSessionAcceptsAnswerAndReturnsEvaluationAndReport() throws Exception {
        Cookie session = authenticatedSession("interview-user");

        mockMvc.perform(post("/api/interviews")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "resumeId": 1,
                      "interviewType": "REDIS",
                      "difficulty": "MIDDLE",
                      "maxQuestionCount": 10,
                      "useResume": true
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.sessionId", notNullValue()))
            .andExpect(jsonPath("$.data.status", is("RUNNING")))
            .andExpect(jsonPath("$.data.streamUrl", notNullValue()));

        mockMvc.perform(withCsrf(post("/api/interviews/100/answer")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "messageId": 2001,
                      "content": "Redis supports String, Hash, List and Set for cache and queue scenarios."
                    }
                    """)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.accepted", is(true)))
            .andExpect(jsonPath("$.data.streamUrl", is("/api/interviews/100/stream")));

        mockMvc.perform(get("/api/interviews/100/latest-evaluation").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.score").isNumber())
            .andExpect(jsonPath("$.data.hitPoints").isArray())
            .andExpect(jsonPath("$.data.missingPoints").isArray())
            .andExpect(jsonPath("$.data.followUpNeeded").isBoolean());

        mockMvc.perform(withCsrf(post("/api/interviews/100/finish").cookie(session)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.sessionId", is(100)))
            .andExpect(jsonPath("$.data.status", is("SUMMARY")))
            .andExpect(jsonPath("$.data.streamUrl", is("/api/interviews/100/report/stream")));

        mockMvc.perform(post("/api/interviews/100/report/generate").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.sessionId", is(100)));

        mockMvc.perform(get("/api/interviews/100/report").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.reportId").isNumber())
            .andExpect(jsonPath("$.data.sessionId", is(100)))
            .andExpect(jsonPath("$.data.totalScore").isNumber())
            .andExpect(jsonPath("$.data.moduleScores").isMap())
            .andExpect(jsonPath("$.data.weaknessPoints").isArray());
    }

    @Test
    void resumeAnalysisAndLearningPlanReturnDemoClosedLoopData() throws Exception {
        Cookie session = authenticatedSession("resume-user");

        mockMvc.perform(withCsrf(post("/api/resumes/1/analyze").cookie(session)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.status", is("PARSED")))
            .andExpect(jsonPath("$.data.projects[0].deepDiveQuestions", hasSize(1)));

        mockMvc.perform(withCsrf(post("/api/learning-plans/generate")
                .cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "reportId": 500,
                      "planType": "SEVEN_DAYS"
                    }
                    """)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.days").isArray())
            .andExpect(jsonPath("$.data.days[0].topic", is("HashMap resizing")));

        mockMvc.perform(patch("/api/learning-plans/{planId}/tasks/{taskId}/complete",
                400, "Read knowledge notes").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.days[0].status", is("DONE")));
    }

    @Test
    void missingNonDemoResumeStillReturnsNotFound() throws Exception {
        Cookie session = authenticatedSession("missing-resume-user");

        mockMvc.perform(withCsrf(post("/api/resumes/999/analyze").cookie(session)))
            .andExpect(status().isNotFound());
    }

    @Test
    void pageSupportApisReturnDefinitionsForRemainingFrontendPages() throws Exception {
        Cookie session = authenticatedSession("page-user");

        mockMvc.perform(get("/api/dashboard/summary").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.stats", hasSize(4)))
            .andExpect(jsonPath("$.data.abilityData", hasSize(6)))
            .andExpect(jsonPath("$.data.recommendedTrainings", hasSize(4)));

        mockMvc.perform(get("/api/projects/pay/training").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.questions", hasSize(5)));

        mockMvc.perform(get("/api/settings").cookie(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code", is(0)))
            .andExpect(jsonPath("$.data.answerMode", is("text")))
            .andExpect(jsonPath("$.data.endpoints", hasSize(4)));
    }

    private Cookie authenticatedSession(String username) throws Exception {
        String email = username + "@example.com";
        requestCode(email);
        return loginWithCode(email, deliveredCodes.get(email));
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
            .andExpect(jsonPath("$.code", is(0)));
    }

    private Cookie loginWithCode(String email, String code) throws Exception {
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
