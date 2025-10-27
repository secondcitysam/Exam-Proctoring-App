package com.ExamSeure102.student.object;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface ObjectDetector {

    record Detection(String name, double confidence, int x1, int y1, int x2, int y2) {}

    List<Detection> detect(MultipartFile frame);
}
