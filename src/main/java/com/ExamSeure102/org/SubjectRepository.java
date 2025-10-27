package com.ExamSeure102.org;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    // list
    List<Subject> findByDepartmentId(Long departmentId);
    List<Subject> findByDepartment_College_Id(Long collegeId);

    // uniqueness checks
    boolean existsByDepartmentIdAndCourseCode(Long departmentId, String courseCode);
    boolean existsByDepartmentIdAndName(Long departmentId, String name);
}
