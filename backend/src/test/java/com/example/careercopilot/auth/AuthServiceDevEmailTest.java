package com.example.careercopilot.auth;

import com.example.careercopilot.user.UserProfilePersistenceService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceDevEmailTest {

    @Test
    void requestEmailCodeReturnsDebugCodeForDevelopmentSender() {
        AuthEmailCodeRepository emailCodes = mock(AuthEmailCodeRepository.class);
        when(emailCodes.findFirstByEmailAndConsumedAtIsNullOrderByCreatedAtDesc("dev@example.com"))
            .thenReturn(Optional.empty());
        when(emailCodes.countByEmailAndCreatedAtAfter(any(), any())).thenReturn(0L);
        when(emailCodes.countByRequestIpAndCreatedAtAfter(any(), any())).thenReturn(0L);
        when(emailCodes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AuthService service = new AuthService(
            mock(UserProfilePersistenceService.class),
            mock(AuthAccountRepository.class),
            mock(AuthSessionRepository.class),
            emailCodes,
            new DevEmailCodeSender()
        );

        EmailCodeResponse response = service.requestEmailCode(
            new EmailCodeRequest("dev@example.com"),
            "127.0.0.1"
        );

        assertEquals("dev@example.com", response.email());
        assertNotNull(response.debugCode());
        assertEquals(6, response.debugCode().length());
    }
}
