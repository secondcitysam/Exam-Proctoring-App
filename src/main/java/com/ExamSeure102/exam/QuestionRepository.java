// src/main/java/com/ExamSeure102/exam/QuestionRepository.java
package com.ExamSeure102.exam;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByTestIdOrderByIdxAsc(Long testId);
    long countByTestId(Long testId);

    @Query("""
      select distinct q
      from Question q
      left join fetch q.options o
      where q.test.id = :testId
      order by q.idx asc
    """)
    List<Question> findWithOptionsByTestIdOrderByIdxAsc(@Param("testId") Long testId);
}
