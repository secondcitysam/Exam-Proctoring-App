package com.ExamSeure102.org;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;

/**
 * Represents a Department without Lombok.
 */
@Entity
@Table(
        name = "department",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_dept_college_code", columnNames = {"college_id", "code"}),
                @UniqueConstraint(name = "uk_dept_college_name", columnNames = {"college_id", "name"})
        }
)
public class Department extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "college_id")
    private College college;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    // =======================
    // Constructors
    // =======================
    public Department() {
    }

    public Department(College college, String code, String name) {
        this.college = college;
        this.code = code;
        this.name = name;
    }

    // =======================
    // Getters & Setters
    // =======================
    public College getCollege() {
        return college;
    }

    public void setCollege(College college) {
        this.college = college;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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
        private College college;
        private String code;
        private String name;

        public Builder college(College college) {
            this.college = college;
            return this;
        }

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Department build() {
            return new Department(college, code, name);
        }
    }
}
