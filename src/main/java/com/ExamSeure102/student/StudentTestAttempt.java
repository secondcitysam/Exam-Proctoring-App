// src/main/java/com/ExamSeure102/student/StudentTestAttempt.java
package com.ExamSeure102.student;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.exam.Test;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_test_attempt",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_attempt_user_test",
                columnNames = {"user_id", "test_id"}
        )
)
public class StudentTestAttempt extends BaseEntity {

    public enum Status {
        CREATED,    // allocated but not started
        STARTED,    // in progress
        SUBMITTED,  // student clicked submit
        AUTO_SUBMITTED // auto-kicked by proctoring/time
    }

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "test_id")
    private Test test;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status = Status.CREATED;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    // ===== getters/setters =====
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }

    public Test getTest() { return test; }
    public void setTest(Test test) { this.test = test; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
}
