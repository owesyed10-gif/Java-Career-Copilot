package com.example.careercopilot;

import org.junit.jupiter.api.Test;

import jakarta.persistence.Transient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceSkeletonTest {

    @Test
    void migrationDefinesCoreTablesAndIndexes() throws IOException {
        String migration = readMigration();

        assertAll(
            () -> assertTrue(migration.contains("create extension if not exists vector")),
            () -> assertContainsAll(migration, List.of(
                "create table t_career_user_profile",
                "create table t_career_resume",
                "create table t_career_resume_project",
                "create table t_career_knowledge_document",
                "create table t_career_knowledge_chunk",
                "create table t_career_interview_session",
                "create table t_career_interview_message",
                "create table t_career_answer_evaluation",
                "create table t_career_interview_report",
                "create table t_career_learning_plan",
                "create table t_career_agent_tool_call_log"
            )),
            () -> assertContainsAll(migration, List.of(
                "idx_t_career_knowledge_chunk_document",
                "idx_t_career_knowledge_chunk_category",
                "idx_t_career_knowledge_chunk_embedding",
                "idx_t_career_interview_message_session",
                "idx_t_career_answer_evaluation_session"
            ))
        );
    }

    @Test
    void domainEntitiesAndRepositoriesExistForCoreTables() {
        assertAll(
            () -> assertClassExists("com.example.careercopilot.user.UserProfile"),
            () -> assertClassExists("com.example.careercopilot.user.UserProfileRepository"),
            () -> assertClassExists("com.example.careercopilot.resume.Resume"),
            () -> assertClassExists("com.example.careercopilot.resume.ResumeRepository"),
            () -> assertClassExists("com.example.careercopilot.resume.ResumeProject"),
            () -> assertClassExists("com.example.careercopilot.resume.ResumeProjectRepository"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeDocument"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeDocumentRepository"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeChunk"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeChunkRepository"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewSession"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewSessionRepository"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewMessage"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewMessageRepository"),
            () -> assertClassExists("com.example.careercopilot.interview.AnswerEvaluation"),
            () -> assertClassExists("com.example.careercopilot.interview.AnswerEvaluationRepository"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewReport"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewReportRepository"),
            () -> assertClassExists("com.example.careercopilot.learning.LearningPlan"),
            () -> assertClassExists("com.example.careercopilot.learning.LearningPlanRepository"),
            () -> assertClassExists("com.example.careercopilot.agent.AgentToolCallLog"),
            () -> assertClassExists("com.example.careercopilot.agent.AgentToolCallLogRepository")
        );
    }

    @Test
    void mapperAndPersistenceServicesExistForCoreModules() {
        assertAll(
            () -> assertClassExists("com.example.careercopilot.user.UserProfileMapper"),
            () -> assertClassExists("com.example.careercopilot.user.UserProfilePersistenceService"),
            () -> assertClassExists("com.example.careercopilot.resume.ResumeMapper"),
            () -> assertClassExists("com.example.careercopilot.resume.ResumePersistenceService"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeMapper"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgePersistenceService"),
            () -> assertClassExists("com.example.careercopilot.knowledge.KnowledgeVectorRepository"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewMapper"),
            () -> assertClassExists("com.example.careercopilot.interview.InterviewPersistenceService"),
            () -> assertClassExists("com.example.careercopilot.learning.LearningPlanMapper"),
            () -> assertClassExists("com.example.careercopilot.learning.LearningPlanPersistenceService"),
            () -> assertClassExists("com.example.careercopilot.agent.AgentToolCallLogMapper"),
            () -> assertClassExists("com.example.careercopilot.agent.AgentToolCallLogPersistenceService")
        );
    }

    @Test
    void jsonbFieldsUseHibernateJsonTypeAndVectorUsesJdbcTemplateRepository() throws Exception {
        assertAll(
            () -> assertJsonField("com.example.careercopilot.resume.Resume", "profileJson"),
            () -> assertJsonField("com.example.careercopilot.resume.Resume", "riskJson"),
            () -> assertJsonField("com.example.careercopilot.resume.ResumeProject", "techStack"),
            () -> assertJsonField("com.example.careercopilot.knowledge.KnowledgeChunk", "metadata"),
            () -> assertJsonField("com.example.careercopilot.interview.InterviewReport", "reportJson"),
            () -> assertJsonField("com.example.careercopilot.learning.LearningPlan", "planJson"),
            () -> assertJsonField("com.example.careercopilot.agent.AgentToolCallLog", "tokenUsage"),
            () -> assertNotNull(
                Class.forName("com.example.careercopilot.knowledge.KnowledgeChunk")
                    .getDeclaredField("embedding")
                    .getAnnotation(Transient.class),
                "KnowledgeChunk.embedding must be handled outside JPA"
            )
        );
    }

    private static String readMigration() throws IOException {
        try (var stream = PersistenceSkeletonTest.class.getResourceAsStream("/db/migration/V1__init_schema.sql")) {
            assertNotNull(stream, "V1__init_schema.sql must exist");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).toLowerCase();
        }
    }

    private static void assertContainsAll(String source, List<String> snippets) {
        snippets.forEach(snippet -> assertTrue(source.contains(snippet), "missing: " + snippet));
    }

    private static void assertClassExists(String className) throws ClassNotFoundException {
        assertNotNull(Class.forName(className));
    }

    private static void assertJsonField(String className, String fieldName) throws ClassNotFoundException, NoSuchFieldException {
        Field field = Class.forName(className).getDeclaredField(fieldName);
        JdbcTypeCode typeCode = field.getAnnotation(JdbcTypeCode.class);
        assertNotNull(typeCode, className + "." + fieldName + " must use @JdbcTypeCode");
        assertEquals(SqlTypes.JSON, typeCode.value());
    }
}
