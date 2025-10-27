package com.ExamSeure102.student;

import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.org.College;
import com.ExamSeure102.org.Department;
import jakarta.persistence.*;

@Entity
@Table(name = "student_profile")
public class StudentProfile extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", unique = true)
    private AppUser user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "college_id")
    private College college;

    @ManyToOne(optional = false)
    @JoinColumn(name = "department_id")
    private Department department;

    private String className;
    private String divisionName;
    private String enrollmentNo;
    private String profilePicUrl;

    // getters/setters
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }

    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getDivisionName() { return divisionName; }
    public void setDivisionName(String divisionName) { this.divisionName = divisionName; }

    public String getEnrollmentNo() { return enrollmentNo; }
    public void setEnrollmentNo(String enrollmentNo) { this.enrollmentNo = enrollmentNo; }

    public String getProfilePicUrl() { return profilePicUrl; }
    public void setProfilePicUrl(String profilePicUrl) { this.profilePicUrl = profilePicUrl; }


}
