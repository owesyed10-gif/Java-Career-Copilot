package com.example.careercopilot.knowledge.embedding;

import java.util.List;

public interface EmbeddingService {
    List<Float> embed(String text);
    int dimension();
}
