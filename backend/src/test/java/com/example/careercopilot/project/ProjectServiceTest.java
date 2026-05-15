package com.example.careercopilot.project;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.project.dto.response.ProjectTrainingResponse;
import com.example.careercopilot.resume.Resume;
import com.example.careercopilot.resume.ResumePersistenceService;
import com.example.careercopilot.resume.ResumeProject;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProjectServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void trainingBuildsProjectSpecificQuestionsFromResumeAnalysis() {
        ResumePersistenceService persistence = mock(ResumePersistenceService.class);
        AuthService authService = mock(AuthService.class);
        ResumeProject project = new ResumeProject();
        project.setId(42L);
        project.setResumeId(9L);
        project.setName("库存扣减系统");
        project.setBusinessDesc("高并发下单时扣减库存并发送 Kafka 消息。");
        project.setRoleDesc("负责 Redis 预扣减、MySQL 最终一致性和 MQ 补偿。");
        project.setKeywords(objectMapper.valueToTree(List.of("库存", "Redis", "Kafka", "一致性")));
        project.setRiskPoints(objectMapper.valueToTree(List.of("Redis 与 MySQL 数据一致性需要讲清楚")));
        project.setDeepDiveQuestions(objectMapper.valueToTree(List.of(
            "Redis 预扣减成功但数据库扣减失败怎么办？",
            "Kafka 消息重复消费如何保证幂等？"
        )));
        project.setTechStack(objectMapper.valueToTree(List.of("Redis", "Kafka", "MySQL")));
        Resume resume = new Resume();
        resume.setId(9L);
        resume.setUserId(1L);
        when(persistence.findAllProjects()).thenReturn(List.of(project));
        when(persistence.findResume(9L)).thenReturn(Optional.of(resume));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        ProjectService service = new ProjectService(persistence, objectMapper, authService);

        ProjectTrainingResponse response = service.training("42");

        assertEquals("42", response.projectId());
        assertEquals("库存扣减系统", response.projectName());
        assertEquals("一致性", response.activeDimension());
        assertTrue(response.dimensions().contains("库存"));
        assertTrue(response.dimensions().contains("一致性"));
        assertTrue(response.questions().contains("Redis 预扣减成功但数据库扣减失败怎么办？"));
        assertTrue(response.questions().contains("Kafka 消息重复消费如何保证幂等？"));
        assertTrue(response.questions().stream().anyMatch(question -> question.contains("Redis 与 MySQL 数据一致性")));
        assertTrue(response.knowledgeCards().contains("Redis"));
        assertTrue(response.knowledgeCards().contains("Kafka"));
    }
    @Test
    void trainingRejectsProjectOwnedByAnotherUser() {
        ResumePersistenceService persistence = mock(ResumePersistenceService.class);
        AuthService authService = mock(AuthService.class);
        ResumeProject project = new ResumeProject();
        project.setId(43L);
        project.setResumeId(10L);
        project.setName("private project");
        Resume resume = new Resume();
        resume.setId(10L);
        resume.setUserId(2L);
        when(persistence.findAllProjects()).thenReturn(List.of(project));
        when(persistence.findResume(10L)).thenReturn(Optional.of(resume));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));

        ProjectService service = new ProjectService(persistence, objectMapper, authService);

        assertThrows(ResponseStatusException.class, () -> service.training("43"));
    }
}
