package com.example.careercopilot.resume;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class ResumePersistenceServiceTest {

    @Test
    void replacesProfileAndProjectsAsOneOperation() {
        ResumeRepository resumeRepository = mock(ResumeRepository.class);
        ResumeProjectRepository projectRepository = mock(ResumeProjectRepository.class);
        ResumePersistenceService service = new ResumePersistenceService(
            resumeRepository, projectRepository, new ObjectMapper()
        );
        Resume resume = new Resume();
        resume.setId(9L);
        when(resumeRepository.save(resume)).thenReturn(resume);
        ResumeAnalysisPayload payload = new ResumeAnalysisPayload(
            4,
            "Java Engineer",
            List.of("Java", "Redis"),
            List.of(new ResumeAnalysisPayload.ProjectPayload(
                "Payment", "Developer", "Refunds", List.of("Java"),
                List.of("idempotency"), List.of("fund consistency"),
                List.of("How are duplicate refunds prevented?")
            )),
            List.of("Add measurable outcomes")
        );

        service.replaceAnalysis(resume, payload);

        assertEquals("Java Engineer", resume.getProfileJson().get("targetRole").asText());
        assertEquals("ANALYZED", resume.getParseStatus());
        verify(projectRepository).deleteByResumeId(9L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<ResumeProject>> projectsCaptor = ArgumentCaptor.forClass(Iterable.class);
        verify(projectRepository).saveAll(projectsCaptor.capture());
        ResumeProject savedProject = projectsCaptor.getValue().iterator().next();
        assertEquals(
            "How are duplicate refunds prevented?",
            savedProject.getDeepDiveQuestions().get(0).asText()
        );
    }
}
