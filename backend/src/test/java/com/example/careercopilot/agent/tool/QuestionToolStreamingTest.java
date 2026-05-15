package com.example.careercopilot.agent.tool;

import com.example.careercopilot.agent.llm.ChatLlmService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QuestionToolStreamingTest {

    @Test
    void streamsMainQuestionDeltasFromProvider() {
        ChatLlmService llm = mock(ChatLlmService.class);
        when(llm.chatStream(anyString(), anyString(), any())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Consumer<String> callback = invocation.getArgument(2);
            callback.accept("HashMap ");
            callback.accept("如何扩容？");
            return "HashMap 如何扩容？";
        });
        QuestionTool tool = new QuestionTool(llm);
        List<String> deltas = new ArrayList<>();

        QuestionTool.GeneratedQuestion generated = tool.generateMainQuestionStreaming(
            "JAVA_BASIC", "MIDDLE", List.of(), deltas::add);

        assertThat(deltas).containsExactly("HashMap ", "如何扩容？");
        assertThat(generated.question()).isEqualTo("HashMap 如何扩容？");
        assertThat(generated.expectedPoints()).isNotEmpty();
    }

    @Test
    void streamsFollowUpDeltasFromProvider() {
        ChatLlmService llm = mock(ChatLlmService.class);
        when(llm.chatStream(anyString(), anyString(), any())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Consumer<String> callback = invocation.getArgument(2);
            callback.accept("请解释 ");
            callback.accept("哈希冲突。");
            return "请解释 哈希冲突。";
        });
        QuestionTool tool = new QuestionTool(llm);
        List<String> deltas = new ArrayList<>();

        QuestionTool.GeneratedQuestion generated = tool.generateFollowUpStreaming(
            "HashMap", List.of("哈希冲突"), deltas::add);

        assertThat(deltas).containsExactly("请解释 ", "哈希冲突。");
        assertThat(generated.expectedPoints()).containsExactly("哈希冲突");
    }

    @Test
    void templateFallbackAvoidsAlreadyAskedTopic() {
        QuestionTool tool = new QuestionTool(null);
        StringBuilder streamed = new StringBuilder();

        QuestionTool.GeneratedQuestion generated = tool.generateMainQuestionStreaming(
            "REDIS",
            "MIDDLE",
            List.of(),
            List.of("Redis 有哪些常见的数据结构"),
            streamed::append
        );

        assertThat(generated.question()).doesNotContain("Redis 有哪些常见的数据结构");
        assertThat(streamed.toString()).isEqualTo(generated.question());
    }
}
