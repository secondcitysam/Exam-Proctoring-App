package com.ExamSeure102.student;

import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.exam.Test;
import jakarta.persistence.*;

@Entity
@Table(name = "student_face_verification",
        uniqueConstraints = @UniqueConstraint(name = "uk_face_user_test", columnNames = {"user_id","test_id"}))
public class StudentFaceVerification extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "test_id")
    private Test test;

    @Column(nullable = false)
    private boolean verified = false;

    private Double score;
    private String message;

    // getters/setters
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }

    public Test getTest() { return test; }
    public void setTest(Test test) { this.test = test; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }


}
