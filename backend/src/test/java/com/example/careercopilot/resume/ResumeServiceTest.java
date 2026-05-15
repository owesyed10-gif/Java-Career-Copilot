package com.example.careercopilot.resume;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.file.DocumentParserFactory;
import com.example.careercopilot.file.FileStorageService;
import com.example.careercopilot.resume.dto.response.ResumeAnalysisResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResumeServiceTest {

    @Test
    void analyzeRunsAiAndPersistsResult() {
        ResumePersistenceService persistence = mock(ResumePersistenceService.class);
        ResumeAnalysisTool analysisTool = mock(ResumeAnalysisTool.class);
        ResumeMapper mapper = mock(ResumeMapper.class);
        Resume resume = new Resume();
        resume.setId(8L);
        resume.setUserId(1L);
        resume.setRawText("Java and Redis payment experience");
        AuthService authService = mock(AuthService.class);
        ResumeAnalysisPayload payload = new ResumeAnalysisPayload(
            3, "Java Engineer", List.of("Java", "Redis"), List.of(), List.of()
        );
        ResumeAnalysisResponse expected = new ResumeAnalysisResponse(8L, "ANALYZED", null, List.of());
        when(persistence.findResume(8L)).thenReturn(Optional.of(resume));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(analysisTool.analyze(resume.getRawText())).thenReturn(payload);
        when(persistence.replaceAnalysis(resume, payload)).thenReturn(resume);
        when(persistence.findProjectsByResume(8L)).thenReturn(List.of());
        when(mapper.toAnalysisResponse(resume, List.of())).thenReturn(expected);

        ResumeService service = new ResumeService(
            persistence,
            mock(FileStorageService.class),
            mock(DocumentParserFactory.class),
            mapper,
            authService,
            analysisTool
        );

        ResumeAnalysisResponse actual = service.analyze(8L);

        assertEquals(expected, actual);
        verify(analysisTool).analyze("Java and Redis payment experience");
        verify(persistence).replaceAnalysis(resume, payload);
    }

    @Test
    void analyzeReturnsExistingResultWhenRawTextIsUnavailable() {
        ResumePersistenceService persistence = mock(ResumePersistenceService.class);
        ResumeAnalysisTool analysisTool = mock(ResumeAnalysisTool.class);
        ResumeMapper mapper = mock(ResumeMapper.class);
        Resume resume = new Resume();
        resume.setId(1L);
        resume.setUserId(1L);
        resume.setParseStatus("ANALYZED");
        AuthService authService = mock(AuthService.class);
        ResumeAnalysisResponse expected = new ResumeAnalysisResponse(1L, "ANALYZED", null, List.of());
        when(persistence.findResume(1L)).thenReturn(Optional.of(resume));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        when(persistence.findProjectsByResume(1L)).thenReturn(List.of());
        when(mapper.toAnalysisResponse(resume, List.of())).thenReturn(expected);
        ResumeService service = new ResumeService(
            persistence, mock(FileStorageService.class), mock(DocumentParserFactory.class), mapper,
            authService, analysisTool
        );

        ResumeAnalysisResponse actual = service.analyze(1L);

        assertEquals(expected, actual);
        verifyNoInteractions(analysisTool);
    }

    @Test
    void analyzeRejectsResumeOwnedByAnotherUser() {
        ResumePersistenceService persistence = mock(ResumePersistenceService.class);
        AuthService authService = mock(AuthService.class);
        Resume resume = new Resume();
        resume.setId(9L);
        resume.setUserId(2L);
        resume.setRawText("private resume");
        when(persistence.findResume(9L)).thenReturn(Optional.of(resume));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        ResumeAnalysisTool analysisTool = mock(ResumeAnalysisTool.class);
        ResumeService service = new ResumeService(
            persistence,
            mock(FileStorageService.class),
            mock(DocumentParserFactory.class),
            mock(ResumeMapper.class),
            authService,
            analysisTool
        );

        assertThrows(ResponseStatusException.class, () -> service.analyze(9L));
        verifyNoInteractions(analysisTool);
    }
}
