package com.example.careercopilot.resume;

import com.example.careercopilot.common.ApiResponse;
import com.example.careercopilot.resume.dto.response.ResumeAnalysisResponse;
import com.example.careercopilot.resume.dto.response.ResumeUploadResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping("/upload")
    public ApiResponse<ResumeUploadResponse> upload(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(resumeService.upload(file));
    }

    @PostMapping("/{id}/analyze")
    public ApiResponse<ResumeAnalysisResponse> analyze(@PathVariable long id) {
        return ApiResponse.ok(resumeService.analyze(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<ResumeAnalysisResponse> getResume(@PathVariable long id) {
        return ApiResponse.ok(resumeService.get(id));
    }

    @GetMapping("/{id}/deep-dive-questions")
    public ApiResponse<List<String>> deepDiveQuestions(@PathVariable long id) {
        return ApiResponse.ok(resumeService.deepDiveQuestions(id).stream()
            .flatMap(p -> p.deepDiveQuestions().stream())
            .toList());
    }
}
