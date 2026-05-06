package com.example.careercopilot.interview;

import com.example.careercopilot.common.ApiResponse;
import com.example.careercopilot.interview.dto.request.AnswerRequest;
import com.example.careercopilot.interview.dto.request.CreateInterviewRequest;
import com.example.careercopilot.interview.dto.response.AnswerResponse;
import com.example.careercopilot.interview.dto.response.EvaluationResponse;
import com.example.careercopilot.interview.dto.response.FinishResponse;
import com.example.careercopilot.interview.dto.response.InterviewReportResponse;
import com.example.careercopilot.interview.dto.response.InterviewSessionResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping
    public ApiResponse<InterviewSessionResponse> createInterview(@Valid @RequestBody CreateInterviewRequest request) {
        return ApiResponse.ok(interviewService.createInterview(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<InterviewSessionResponse> getInterview(@PathVariable long id) {
        return ApiResponse.ok(interviewService.getInterview(id));
    }

    @PostMapping("/{id}/answer")
    public ApiResponse<AnswerResponse> answer(@PathVariable long id, @Valid @RequestBody AnswerRequest request) {
        return ApiResponse.ok(interviewService.answer(id, request));
    }

    @GetMapping("/{id}/latest-evaluation")
    public ApiResponse<EvaluationResponse> latestEvaluation(@PathVariable long id) {
        return ApiResponse.ok(interviewService.latestEvaluation(id));
    }

    @PostMapping("/{id}/finish")
    public ApiResponse<FinishResponse> finish(@PathVariable long id) {
        return ApiResponse.ok(interviewService.finish(id));
    }

    @GetMapping("/{id}/report")
    public ApiResponse<InterviewReportResponse> report(@PathVariable long id) {
        return ApiResponse.ok(interviewService.report(id));
    }

    @PostMapping("/{id}/report/generate")
    public ApiResponse<InterviewReportResponse> generateReport(@PathVariable long id) {
        return ApiResponse.ok(interviewService.generateReport(id));
    }
}
