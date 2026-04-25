package com.example.careercopilot.resume;

import com.example.careercopilot.auth.AuthService;
import com.example.careercopilot.file.DocumentParserFactory;
import com.example.careercopilot.file.FileStorageService;
import com.example.careercopilot.resume.dto.response.ResumeAnalysisResponse;
import com.example.careercopilot.resume.dto.response.ResumeProfileVO;
import com.example.careercopilot.resume.dto.response.ResumeProjectVO;
import com.example.careercopilot.resume.dto.response.ResumeUploadResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);

    private final ResumePersistenceService persistence;
    private final FileStorageService fileStorage;
    private final DocumentParserFactory parserFactory;
    private final ResumeMapper mapper;
    private final AuthService authService;
    private final ResumeAnalysisTool analysisTool;

    public ResumeService(ResumePersistenceService persistence, FileStorageService fileStorage,
                         DocumentParserFactory parserFactory, ResumeMapper mapper, AuthService authService,
                         ResumeAnalysisTool analysisTool) {
        this.persistence = persistence;
        this.fileStorage = fileStorage;
        this.parserFactory = parserFactory;
        this.mapper = mapper;
        this.authService = authService;
        this.analysisTool = analysisTool;
    }

    public ResumeUploadResponse upload(MultipartFile file) {
        String storedName = fileStorage.store(file);
        String fileType = extractFileType(file.getOriginalFilename());

        Resume resume = new Resume();
        resume.setUserId(authService.currentUser().userId());
        resume.setFileName(file.getOriginalFilename());
        resume.setFileUrl(storedName);
        resume.setFileType(fileType);
        resume.setParseStatus("UPLOADED");

        try {
            String rawText = parserFactory.parse(storedName);
            resume.setRawText(rawText);
            resume.setParseStatus("PARSED");
        } catch (Exception e) {
            log.warn("Failed to parse resume file: {}", file.getOriginalFilename(), e);
        }

        Resume saved = persistence.saveResume(resume);
        return mapper.toUploadResponse(saved);
    }

    public ResumeAnalysisResponse analyze(long resumeId) {
        Resume resume = requireOwnedResume(resumeId);
        if (resume.getRawText() == null || resume.getRawText().isBlank()) {
            return mapper.toAnalysisResponse(resume, persistence.findProjectsByResume(resumeId));
        }
        ResumeAnalysisPayload payload = analysisTool.analyze(resume.getRawText());
        Resume analyzed = persistence.replaceAnalysis(resume, payload);
        return mapper.toAnalysisResponse(analyzed, persistence.findProjectsByResume(resumeId));
    }

    public ResumeAnalysisResponse get(long resumeId) {
        Resume resume = persistence.findResume(resumeId).orElse(null);
        if (resume == null) {
            if (resumeId == 1L) {
                return demoResumeAnalysis();
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历不存在");
        }
        requireOwned(resume);
        List<ResumeProject> projects = persistence.findProjectsByResume(resumeId);
        return mapper.toAnalysisResponse(resume, projects);
    }

    public List<ResumeProjectVO> deepDiveQuestions(long resumeId) {
        requireOwnedResume(resumeId);
        List<ResumeProject> projects = persistence.findProjectsByResume(resumeId);
        return projects.stream()
            .map(mapper::toProjectVO)
            .filter(p -> !p.deepDiveQuestions().isEmpty())
            .toList();
    }

    private Resume requireOwnedResume(long resumeId) {
        Resume resume = persistence.findResume(resumeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "简历不存在"));
        requireOwned(resume);
        return resume;
    }

    private void requireOwned(Resume resume) {
        Long currentUserId = authService.currentUser().userId();
        if (!currentUserId.equals(resume.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历不存在");
        }
    }

    private String extractFileType(String fileName) {
        if (fileName == null) return "unknown";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "PDF";
        if (lower.endsWith(".docx")) return "DOCX";
        if (lower.endsWith(".md")) return "MD";
        if (lower.endsWith(".txt")) return "TXT";
        return "unknown";
    }

    private ResumeAnalysisResponse demoResumeAnalysis() {
        ResumeProfileVO profile = new ResumeProfileVO(
            4,
            "Java 后端研发工程师",
            List.of("Java", "Spring Boot", "Redis", "Kafka", "MySQL")
        );
        ResumeProjectVO project = new ResumeProjectVO(
            11L,
            "支付系统",
            List.of("支付", "退款", "分账", "幂等"),
            List.of("资金一致性需要讲清楚", "支付回调幂等和补偿链路需要展开"),
            List.of("如何防止重复退款？", "支付成功但业务回写失败时如何处理？", "回调重复通知如何保证幂等？")
        );
        return new ResumeAnalysisResponse(1L, "PARSED", profile, List.of(project));
    }
}
