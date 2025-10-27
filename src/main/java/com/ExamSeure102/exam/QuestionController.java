package com.ExamSeure102.exam;

import com.ExamSeure102.exam.dto.QuestionDTOs.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class QuestionController {

    private final QuestionService service;
    private final TestService testService; // for proctoring

    // ===== Constructor (replaces @RequiredArgsConstructor) =====
    public QuestionController(QuestionService service, TestService testService) {
        this.service = service;
        this.testService = testService;
    }

    @GetMapping("/tests/{testId}/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<QuestionResponse>> list(@PathVariable Long testId) {
        return ResponseEntity.ok(service.list(testId));
    }

    @PostMapping("/tests/{testId}/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createOrBulk(@PathVariable Long testId, @RequestBody @Valid Map<String, Object> body) {
        if (body.containsKey("questions")) {
            var bulk = new com.fasterxml.jackson.databind.ObjectMapper().convertValue(body, BulkCreateRequest.class);
            var created = service.bulkCreate(testId, bulk);
            return ResponseEntity.created(URI.create("/api/admin/tests/" + testId + "/questions")).body(created);
        } else {
            var one = new com.fasterxml.jackson.databind.ObjectMapper().convertValue(body, CreateQuestionRequest.class);
            var created = service.create(testId, one);
            return ResponseEntity.created(URI.create("/api/admin/tests/" + testId + "/questions/" + created.id())).body(created);
        }
    }

    @PutMapping("/questions/{questionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<QuestionResponse> update(@PathVariable Long questionId, @RequestBody @Valid UpdateQuestionRequest req) {
        return ResponseEntity.ok(service.update(questionId, req));
    }

    @DeleteMapping("/questions/{questionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long questionId) {
        service.delete(questionId);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }

    @PostMapping("/tests/{testId}/questions/reorder")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<QuestionResponse>> reorder(@PathVariable Long testId, @RequestBody @Valid ReorderRequest req) {
        return ResponseEntity.ok(service.reorder(testId, req));
    }

    // ===== Proctoring passthrough to TestService =====
    @GetMapping("/tests/{testId}/proctoring")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getProctoring(@PathVariable Long testId) {
        return ResponseEntity.ok(testService.getProctoring(testId));
    }

    @PutMapping("/tests/{testId}/proctoring")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateProctoring(
            @PathVariable Long testId,
            @RequestBody @Valid com.ExamSeure102.exam.dto.QuestionDTOs.UpdateProctoringSettingsRequest req) {
        return ResponseEntity.ok(testService.updateProctoring(testId, req));
    }
}
