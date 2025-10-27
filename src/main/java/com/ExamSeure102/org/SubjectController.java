package com.ExamSeure102.org;

import com.ExamSeure102.org.dto.SubjectDTOs.CreateSubjectRequest;
import com.ExamSeure102.org.dto.SubjectDTOs.SubjectResponse;
import com.ExamSeure102.org.dto.SubjectDTOs.UpdateSubjectRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/subjects")
public class SubjectController {

    private final SubjectService service;

    // ✅ Manual constructor instead of Lombok @RequiredArgsConstructor
    public SubjectController(SubjectService service) {
        this.service = service;
    }

    /** List subjects; optional filter by departmentId */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<SubjectResponse>> list(@RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(service.list(departmentId));
    }

    /** Create subject in a department */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubjectResponse> create(@RequestBody @Valid CreateSubjectRequest req) {
        var created = service.create(req);
        return ResponseEntity.created(URI.create("/api/admin/subjects/" + created.id())).body(created);
    }

    /** Update subject */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubjectResponse> update(@PathVariable Long id, @RequestBody @Valid UpdateSubjectRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    /** Delete subject */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
