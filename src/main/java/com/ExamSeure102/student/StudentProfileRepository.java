package com.ExamSeure102.student;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);
    boolean existsByCollegeIdAndEnrollmentNo(Long collegeId, String enrollmentNo);
}
