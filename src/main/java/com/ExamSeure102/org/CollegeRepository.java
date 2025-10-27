package com.ExamSeure102.org;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByCustomId(String customId);
    Optional<College> findByAdmin_Id(Long adminUserId);
}