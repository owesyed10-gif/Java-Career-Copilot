package com.example.careercopilot.ai;

public interface ChatModelClient {
    String chat(String systemPrompt, String userPrompt);
}
