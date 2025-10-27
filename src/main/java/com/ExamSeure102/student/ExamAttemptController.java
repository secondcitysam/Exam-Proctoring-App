package com.ExamSeure102.student;

import com.ExamSeure102.student.dto.ExamDTOs;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// src/main/java/com/ExamSeure102/student/ExamAttemptController.java
@RestController
@RequestMapping("/api/exam/attempts")
public class ExamAttemptController {

    private final StudentExamService service;

    public ExamAttemptController(StudentExamService service) { this.service = service; }

    @PostMapping("/{attemptId}/proctor/multi-face")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.ProctorResult> multiFace(
            @PathVariable Long attemptId,
            @RequestParam("file") MultipartFile frame) {
        return ResponseEntity.ok(service.proctorMultiFaceDuringExam(attemptId, frame));
    }

    // (keep the existing endpoints for /proctor/face, /proctor/object, /events, /submit…)
}
