package com.ExamSeure102.student;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentFaceVerificationRepository extends JpaRepository<StudentFaceVerification, Long> {
    Optional<StudentFaceVerification> findByUser_IdAndTest_Id(Long userId, Long testId);
}
