package com.example.careercopilot.agent.llm;

import com.example.careercopilot.ai.StructuredOutputService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChatLlmServiceTest {

    @Test
    void forwardsProviderDeltasAndReturnsCompletedText() {
        MultiLlmProperties properties = new MultiLlmProperties();
        properties.setDefaultProvider("test");
        MultiLlmProperties.LlmProviderConfig config = new MultiLlmProperties.LlmProviderConfig();
        config.setApiKey("test-key");
        config.setApiBaseUrl("https://llm.example.com/v1");
        config.setChatCompletionsPath("/chat/completions");
        config.setModel("test-chat");
        properties.setProviders(Map.of("test", config));

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(once(), requestTo("https://llm.example.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.stream").value(true))
            .andRespond(withSuccess("""
                data: {"choices":[{"delta":{"content":"你"}}]}

                data: {"choices":[{"delta":{"content":"好"}}]}

                data: [DONE]

                """, MediaType.TEXT_EVENT_STREAM));

        ChatLlmService service = new ChatLlmService(
            new LlmProviderSelector(properties),
            new StructuredOutputService(new ObjectMapper()),
            builder
        );
        List<String> deltas = new ArrayList<>();

        String result = service.chatStream("system", "user", deltas::add);

        assertThat(deltas).containsExactly("你", "好");
        assertThat(result).isEqualTo("你好");
        server.verify();
    }
}
