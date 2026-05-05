package com.example.careercopilot.interview;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnswerEvaluationRepository extends JpaRepository<AnswerEvaluation, Long> {
    List<AnswerEvaluation> findBySessionIdOrderByQuestionNoAsc(Long sessionId);
}
