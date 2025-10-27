// src/main/java/com/ExamSeure102/student/StudentProctorEvent.java
package com.ExamSeure102.student;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "student_proctor_event")
public class StudentProctorEvent extends BaseEntity {

    public enum Type {
        FACE_FAIL, MULTI_FACE,
        OBJECT_PHONE, OBJECT_BOOK, OBJECT_SUSPECT,
        TAB_SWITCH, FULLSCREEN_EXIT ,

        VOICE,
        GAZE_AWAY
    }

    @ManyToOne(optional = false) @JoinColumn(name = "attempt_id")
    private StudentTestAttempt attempt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Type type;

    @Column(length = 2048)
    private String message;

    private String evidenceUrl;

    public StudentProctorEvent() {}
    public StudentProctorEvent(StudentTestAttempt attempt, Type type, String message, String evidenceUrl) {
        this.attempt = attempt;
        this.type = type;
        this.message = message;
        this.evidenceUrl = evidenceUrl;
    }

    public StudentTestAttempt getAttempt() { return attempt; }
    public void setAttempt(StudentTestAttempt attempt) { this.attempt = attempt; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getEvidenceUrl() { return evidenceUrl; }
    public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }
}
