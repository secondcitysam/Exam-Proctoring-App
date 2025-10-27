// src/main/java/com/ExamSeure102/student/StudentTestAttemptRepository.java
package com.ExamSeure102.student;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface StudentTestAttemptRepository extends JpaRepository<StudentTestAttempt, Long> {
    Optional<StudentTestAttempt> findByUser_IdAndTest_Id(Long userId, Long testId);
    long countByTest_Id(Long testId);
    List<StudentTestAttempt> findByTest_Id(Long testId);
}
