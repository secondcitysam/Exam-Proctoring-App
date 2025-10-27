package com.ExamSeure102.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TestRepository extends JpaRepository<Test, Long> {
    // List
    List<Test> findBySubjectId(Long subjectId);
    List<Test> findBySubject_Department_College_Id(Long collegeId);

    // Uniqueness
    Optional<Test> findByTestCode(String testCode);
    boolean existsByTestCode(String testCode);

    // Useful filters (optional)
    List<Test> findBySubject_Department_College_IdAndStartTimeBetween(Long collegeId, LocalDateTime from, LocalDateTime to);
}
