// src/main/java/com/ExamSeure102/student/StudentProctorEventRepository.java
package com.ExamSeure102.student;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentProctorEventRepository extends JpaRepository<StudentProctorEvent, Long> {
    List<StudentProctorEvent> findByAttempt_IdOrderByCreatedAtAsc(Long attemptId);
}
