package com.ExamSeure102.student;

import com.ExamSeure102.student.dto.StudentDTOs.ObjectDetectionResponse;
import com.ExamSeure102.student.object.ObjectDetector;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/student/proctor")
public class StudentProctorController {

    private final ObjectDetector detector;

    public StudentProctorController(ObjectDetector detector) {
        this.detector = detector;
    }

    @PostMapping("/detect")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ObjectDetectionResponse> detect(@RequestParam("frame") MultipartFile frame) {
        var list = detector.detect(frame);
        var dto = new ObjectDetectionResponse(
                list.stream()
                        .map(d -> new com.ExamSeure102.student.dto.StudentDTOs.DetectionBox(
                                d.name(), d.confidence(), d.x1(), d.y1(), d.x2(), d.y2()))
                        .collect(Collectors.toList())
        );
        return ResponseEntity.ok(dto);
    }
}
