// src/main/java/com/ExamSeure102/student/StudentAnswerRepository.java
package com.ExamSeure102.student;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, Long> {
    List<StudentAnswer> findByAttempt_Id(Long attemptId);
    Optional<StudentAnswer> findByAttempt_IdAndQuestion_Id(Long attemptId, Long questionId);
}
