package com.ExamSeure102.student;

import com.ExamSeure102.student.dto.ExamDTOs;
import com.ExamSeure102.student.dto.StudentDTOs.FaceVerifyResponse;
import com.ExamSeure102.student.dto.StudentDTOs.StartExamResponse;
import com.ExamSeure102.student.dto.StudentDTOs.UpcomingResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/student")
public class StudentExamController {

    private final StudentExamService service;

    public StudentExamController(StudentExamService service) {
        this.service = service;
    }

    @GetMapping("/upcoming")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<UpcomingResponse> upcoming() {
        return ResponseEntity.ok(service.upcoming());
    }

    @PostMapping("/tests/{testId}/verify-face")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<FaceVerifyResponse> verifyFace(
            @PathVariable Long testId,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(service.verifyFace(testId, file));
    }

    @PostMapping("/tests/{testId}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StartExamResponse> start(@PathVariable Long testId) {
        return ResponseEntity.ok(service.startExam(testId));
    }

    @GetMapping("/tests/{testId}/paper")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.PaperResponse> paper(@PathVariable Long testId) {
        return ResponseEntity.ok(service.paper(testId));
    }

    @PostMapping("/attempts/{attemptId}/answers")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.AnswerDTO> saveAnswer(@PathVariable Long attemptId, @RequestBody ExamDTOs.SaveAnswerRequest req) {
        return ResponseEntity.ok(service.saveAnswer(attemptId, req));
    }

    @PostMapping(value = "/attempts/{attemptId}/proctor/face-snapshot", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.ProctorResult> faceSnap(@PathVariable Long attemptId, @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(service.proctorFaceDuringExam(attemptId, file));
    }

    @PostMapping(value = "/attempts/{attemptId}/proctor/object-snapshot", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.ProctorResult> objectSnap(@PathVariable Long attemptId, @RequestPart("frame") MultipartFile frame) {
        return ResponseEntity.ok(service.proctorObjectDuringExam(attemptId, frame));
    }

    @PostMapping("/attempts/{attemptId}/proctor/event")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamDTOs.ProctorResult> report(@PathVariable Long attemptId, @RequestBody com.ExamSeure102.student.dto.ExamDTOs.ProctorEventRequest req) {
        return ResponseEntity.ok(service.reportClientEvent(attemptId, req.getType(), req.getMessage()));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<com.ExamSeure102.student.dto.ExamDTOs.SubmitResponse> submit(@PathVariable Long attemptId) {
        return ResponseEntity.ok(service.submitAttempt(attemptId));
    }
// src/main/java/com/ExamSeure102/student/StudentExamController.java

    @PostMapping("/tests/{testId}/mark-face-verified")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<java.util.Map<String, Object>> markFaceVerified(
            @PathVariable Long testId,
            @RequestBody(required = false) java.util.Map<String, Object> body
    ) {
        service.markFaceVerified(testId);
        return ResponseEntity.ok(java.util.Map.of(
                "ok", true,
                "testId", testId
        ));
    }





}
