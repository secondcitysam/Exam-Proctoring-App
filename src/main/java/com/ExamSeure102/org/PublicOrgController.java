package com.ExamSeure102.org;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicOrgController {

    private final CollegeRepository colleges;
    private final DepartmentRepository departments;

    public PublicOrgController(CollegeRepository colleges, DepartmentRepository departments) {
        this.colleges = colleges;
        this.departments = departments;
    }

    @GetMapping("/colleges")
    public ResponseEntity<List<College>> colleges() {
        return ResponseEntity.ok(colleges.findAll());
    }

    @GetMapping("/colleges/{collegeId}/departments")
    public ResponseEntity<List<Department>> departmentsByCollege(@PathVariable Long collegeId) {
        return ResponseEntity.ok(departments.findByCollegeId(collegeId));
    }
}
