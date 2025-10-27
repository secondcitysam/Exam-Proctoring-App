package com.ExamSeure102.student.face;

import com.ExamSeure102.auth.AppUser;
import org.springframework.web.multipart.MultipartFile;

public interface FaceVerifier {
    Result verify(AppUser user, MultipartFile selfie, String referenceImageUrl);

    record Result(boolean verified, Double score, String message) {}
}
