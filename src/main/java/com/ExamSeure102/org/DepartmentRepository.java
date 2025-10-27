package com.ExamSeure102.org;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByCollegeId(Long collegeId);
    boolean existsByCollegeIdAndCode(Long collegeId, String code);
    boolean existsByCollegeIdAndName(Long collegeId, String name);
}