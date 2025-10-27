// src/main/java/com/ExamSeure102/student/face/MultiFaceDetector.java
package com.ExamSeure102.student.face;

import org.springframework.web.multipart.MultipartFile;

public interface MultiFaceDetector {
    int countFaces(MultipartFile frame);
}
