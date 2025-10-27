package com.ExamSeure102.exam;

import com.ExamSeure102.exam.dto.TestDTOs.CreateTestRequest;
import com.ExamSeure102.exam.dto.TestDTOs.TestResponse;
import com.ExamSeure102.exam.dto.TestDTOs.UpdateTestRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/tests")
@RequiredArgsConstructor
public class TestController {

    private final TestService service;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TestResponse>> list(@RequestParam(required = false) Long subjectId) {
        return ResponseEntity.ok(service.list(subjectId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestResponse> create(@RequestBody @Valid CreateTestRequest req) {
        var created = service.create(req);
        return ResponseEntity.created(URI.create("/api/admin/tests/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestResponse> update(@PathVariable Long id, @RequestBody @Valid UpdateTestRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String,String>> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(Map.of("message","Deleted"));
    }

    // TestController.java (add imports as needed)
    @GetMapping("/{id}/meta")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestService.TestMetaResponse> meta(@PathVariable Long id) {
        return ResponseEntity.ok(service.getMeta(id));
    }

    @PostMapping("/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestService.TestMetaResponse> finalizeSet(@PathVariable Long id) {
        return ResponseEntity.ok(service.finalizeQuestions(id));
    }

    @PostMapping("/{id}/unfinalize")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestService.TestMetaResponse> unfinalizeSet(@PathVariable Long id) {
        return ResponseEntity.ok(service.unfinalizeQuestions(id));
    }
    @GetMapping("/{id}/validate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TestService.ValidationResult> validate(@PathVariable Long id) {
        return ResponseEntity.ok(service.validateQuestions(id));
    }

}
