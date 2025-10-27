package com.ExamSeure102.org;

import com.ExamSeure102.org.dto.DepartmentDTOs.CreateDepartmentRequest;
import com.ExamSeure102.org.dto.DepartmentDTOs.DepartmentResponse;
import com.ExamSeure102.org.dto.DepartmentDTOs.UpdateDepartmentRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/departments")
public class DepartmentController {

    private final DepartmentService service;

    // ===== Constructor (replacing @RequiredArgsConstructor) =====
    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DepartmentResponse>> list() {
        return ResponseEntity.ok(service.list());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> create(@RequestBody @Valid CreateDepartmentRequest req) {
        var created = service.create(req);
        return ResponseEntity.created(URI.create("/api/admin/departments/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> update(@PathVariable Long id, @RequestBody @Valid UpdateDepartmentRequest req) {
        return ResponseEntity.ok(service.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
