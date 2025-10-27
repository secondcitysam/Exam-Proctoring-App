package com.ExamSeure102.org;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;

/**
 * Represents a Subject without Lombok.
 */
@Entity
@Table(
        name = "subject",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_subject_dept_code", columnNames = {"department_id", "course_code"}),
                @UniqueConstraint(name = "uk_subject_dept_name", columnNames = {"department_id", "name"})
        }
)
public class Subject extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(name = "course_code", nullable = false)
    private String courseCode;

    @Column(nullable = false)
    private String name;

    // =======================
    // Constructors
    // =======================
    public Subject() {
    }

    public Subject(Department department, String courseCode, String name) {
        this.department = department;
        this.courseCode = courseCode;
        this.name = name;
    }

    // =======================
    // Getters & Setters
    // =======================
    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // =======================
    // Builder (manual)
    // =======================
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Department department;
        private String courseCode;
        private String name;

        public Builder department(Department department) {
            this.department = department;
            return this;
        }

        public Builder courseCode(String courseCode) {
            this.courseCode = courseCode;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Subject build() {
            return new Subject(department, courseCode, name);
        }
    }
}
