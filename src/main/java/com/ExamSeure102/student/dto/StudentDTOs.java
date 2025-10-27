package com.ExamSeure102.student.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class StudentDTOs {

    public record UpcomingTest(
            Long testId,
            String testCode,
            String name,
            LocalDate date,
            LocalTime time,
            Integer durationMinutes,
            String subjectCode,
            String subjectName,
            String departmentCode,
            String departmentName,
            String status,     // UPCOMING / ACTIVE / CLOSED
            boolean canEnter
    ) {}

    public record UpcomingResponse(List<UpcomingTest> tests) {}

    public record FaceVerifyResponse(boolean verified, Double score, String message) {}

    public record StartExamResponse(Long attemptId, String status) {}

    // Proctoring: object detection on uploaded frames
    public record ObjectDetectionRequest(Long testId) {}
    public record DetectionBox(String name, double confidence, int x1, int y1, int x2, int y2) {}
    public record ObjectDetectionResponse(List<DetectionBox> detections) {}
}
