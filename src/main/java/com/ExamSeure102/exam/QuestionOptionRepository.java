// src/main/java/com/ExamSeure102/exam/QuestionOptionRepository.java
package com.ExamSeure102.exam;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestionOptionRepository extends JpaRepository<QuestionOption, Long> {
    List<QuestionOption> findByQuestion_IdOrderByOptIndexAsc(Long questionId);
}
