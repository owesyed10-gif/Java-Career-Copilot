package com.example.careercopilot.auth;

import com.example.careercopilot.user.UserProfile;
import com.example.careercopilot.user.UserProfilePersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class AuthService {

    private static final Duration SESSION_TTL = Duration.ofDays(7);
    private static final Duration CODE_TTL = Duration.ofMinutes(10);
    private static final Duration CODE_COOLDOWN = Duration.ofSeconds(60);
    private static final Duration RATE_WINDOW = Duration.ofHours(1);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_EMAIL_CODES_PER_HOUR = 5;
    private static final int MAX_IP_CODES_PER_HOUR = 20;
    private static final int MAX_VERIFY_ATTEMPTS = 5;

    private final UserProfilePersistenceService userService;
    private final AuthAccountRepository accountRepository;
    private final AuthSessionRepository sessionRepository;
    private final AuthEmailCodeRepository emailCodeRepository;
    private final EmailCodeSender emailCodeSender;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserProfilePersistenceService userService,
                       AuthAccountRepository accountRepository,
                       AuthSessionRepository sessionRepository,
                       AuthEmailCodeRepository emailCodeRepository,
                       EmailCodeSender emailCodeSender) {
        this.userService = userService;
        this.accountRepository = accountRepository;
        this.sessionRepository = sessionRepository;
        this.emailCodeRepository = emailCodeRepository;
        this.emailCodeSender = emailCodeSender;
    }

    @Transactional
    public EmailCodeResponse requestEmailCode(EmailCodeRequest request, String ipAddress) {
        String email = normalizeEmail(request.email());
        LocalDateTime now = LocalDateTime.now();

        AuthEmailCode latest = emailCodeRepository.findFirstByEmailAndConsumedAtIsNullOrderByCreatedAtDesc(email)
            .orElse(null);
        if (latest != null && latest.getCreatedAt().plus(CODE_COOLDOWN).isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait before requesting another code");
        }
        if (emailCodeRepository.countByEmailAndCreatedAtAfter(email, now.minus(RATE_WINDOW)) >= MAX_EMAIL_CODES_PER_HOUR) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many verification code requests");
        }
        if (ipAddress != null && emailCodeRepository.countByRequestIpAndCreatedAtAfter(ipAddress, now.minus(RATE_WINDOW)) >= MAX_IP_CODES_PER_HOUR) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many verification code requests");
        }

        String code = generateNumericCode();
        AuthEmailCode emailCode = new AuthEmailCode();
        emailCode.setEmail(email);
        emailCode.setCodeHash(hash(code));
        emailCode.setRequestIp(ipAddress);
        emailCode.setAttemptCount(0);
        emailCode.setExpiresAt(now.plus(CODE_TTL));
        emailCode.setCreatedAt(now);
        emailCodeRepository.save(emailCode);
        emailCodeSender.send(email, code);

        String debugCode = emailCodeSender instanceof DevEmailCodeSender ? code : null;
        return new EmailCodeResponse(email, (int) CODE_COOLDOWN.toSeconds(), (int) CODE_TTL.toSeconds(), debugCode);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public LoginResult login(LoginRequest request, String userAgent, String ipAddress) {
        String email = normalizeEmail(request.email());
        AuthEmailCode emailCode = emailCodeRepository.findFirstByEmailAndConsumedAtIsNullOrderByCreatedAtDesc(email)
            .orElseThrow(this::badCredentials);
        LocalDateTime now = LocalDateTime.now();

        if (emailCode.getLockedUntil() != null && emailCode.getLockedUntil().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many verification attempts");
        }
        if (emailCode.getExpiresAt().isBefore(now)) {
            throw badCredentials();
        }
        if (!hash(request.code()).equals(emailCode.getCodeHash())) {
            emailCode.setAttemptCount(emailCode.getAttemptCount() + 1);
            if (emailCode.getAttemptCount() >= MAX_VERIFY_ATTEMPTS) {
                emailCode.setLockedUntil(now.plus(LOCK_DURATION));
            }
            emailCodeRepository.save(emailCode);
            throw badCredentials();
        }

        emailCode.setConsumedAt(now);
        emailCodeRepository.save(emailCode);

        AuthAccount account = accountRepository.findByEmail(email)
            .orElseGet(() -> createEmailAccount(email));
        if (!"ACTIVE".equals(account.getStatus())) {
            throw badCredentials();
        }
        account.setLastLoginAt(now);
        account.setUpdatedAt(now);
        accountRepository.save(account);

        UserProfile user = userService.findById(account.getUserId())
            .orElseThrow(this::badCredentials);
        return issueSession(user, account.getUsername(), userAgent, ipAddress);
    }

    @Transactional(readOnly = true)
    public Optional<AuthenticatedUser> resolveSession(String rawToken) {
        return sessionRepository.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), LocalDateTime.now())
            .flatMap(session -> accountRepository.findByUserId(session.getUserId()))
            .flatMap(account -> userService.findById(account.getUserId())
                .map(user -> new AuthenticatedUser(user.getId(), account.getUsername(), user.getNickname())));
    }

    public AuthenticatedUser currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof AuthenticatedUser user) {
            return user;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        sessionRepository.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), LocalDateTime.now())
            .ifPresent(session -> {
                session.setRevokedAt(LocalDateTime.now());
                sessionRepository.save(session);
            });
    }

    private AuthAccount createEmailAccount(String email) {
        UserProfile user = new UserProfile();
        user.setNickname(displayNameFromEmail(email));
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        UserProfile savedUser = userService.save(user);

        AuthAccount account = new AuthAccount();
        account.setUserId(savedUser.getId());
        account.setUsername(displayNameFromEmail(email));
        account.setEmail(email);
        account.setStatus("ACTIVE");
        account.setFailedLoginCount(0);
        account.setCreatedAt(LocalDateTime.now());
        account.setUpdatedAt(LocalDateTime.now());
        return accountRepository.save(account);
    }

    private LoginResult issueSession(UserProfile user, String username, String userAgent, String ipAddress) {
        String rawToken = generateToken();
        AuthSession session = new AuthSession();
        session.setUserId(user.getId());
        session.setTokenHash(hash(rawToken));
        session.setUserAgent(userAgent);
        session.setIpAddress(ipAddress);
        session.setExpiresAt(LocalDateTime.now().plus(SESSION_TTL));
        session.setCreatedAt(LocalDateTime.now());
        sessionRepository.save(session);

        LoginResponse response = new LoginResponse(user.getId(), user.getNickname(), user.getTargetRole());
        return new LoginResult(response, rawToken, SESSION_TTL);
    }

    private String generateNumericCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String displayNameFromEmail(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    private ResponseStatusException badCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or verification code");
    }

    public record LoginResult(LoginResponse response, String rawToken, Duration ttl) {}
}
