package com.example.careercopilot.interview;

import com.example.careercopilot.agent.InterviewAgent;
import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.auth.AuthenticatedUser;
import com.example.careercopilot.interview.dto.request.AnswerRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterviewServiceOwnershipTest {

    @Test
    void answerRejectsSessionOwnedByAnotherUser() {
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        InterviewAgent agent = mock(InterviewAgent.class);
        AuthService authService = mock(AuthService.class);
        InterviewSession session = new InterviewSession();
        session.setId(12L);
        session.setUserId(2L);
        when(persistence.findSession(12L)).thenReturn(Optional.of(session));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        InterviewService service = new InterviewService(
            persistence,
            mock(InterviewMapper.class),
            agent,
            new ObjectMapper(),
            authService
        );

        assertThrows(ResponseStatusException.class,
            () -> service.answer(12L, new AnswerRequest("private answer")));
        verify(persistence, never()).saveMessage(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void reportRejectsSessionOwnedByAnotherUser() {
        InterviewPersistenceService persistence = mock(InterviewPersistenceService.class);
        AuthService authService = mock(AuthService.class);
        InterviewSession session = new InterviewSession();
        session.setId(13L);
        session.setUserId(2L);
        when(persistence.findSession(13L)).thenReturn(Optional.of(session));
        when(authService.currentUser()).thenReturn(new AuthenticatedUser(1L, "user", "User"));
        InterviewService service = new InterviewService(
            persistence,
            mock(InterviewMapper.class),
            mock(InterviewAgent.class),
            new ObjectMapper(),
            authService
        );

        assertThrows(ResponseStatusException.class, () -> service.report(13L));
        verify(persistence, never()).findReport(13L);
    }
}
