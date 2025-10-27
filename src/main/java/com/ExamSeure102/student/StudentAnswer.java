// src/main/java/com/ExamSeure102/student/StudentAnswer.java
package com.ExamSeure102.student;

import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.exam.Question;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_answer",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_answer_attempt_question",
                columnNames = {"attempt_id","question_id"}
        )
)
public class StudentAnswer extends BaseEntity {

    @ManyToOne(optional = false) @JoinColumn(name = "attempt_id")
    private StudentTestAttempt attempt;

    @ManyToOne(optional = false) @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private Integer choiceIndex;

    private LocalDateTime answeredAt;

    public StudentAnswer() {}
    public StudentAnswer(StudentTestAttempt attempt, Question question, Integer choiceIndex) {
        this.attempt = attempt;
        this.question = question;
        this.choiceIndex = choiceIndex;
        this.answeredAt = LocalDateTime.now();
    }

    public StudentTestAttempt getAttempt() { return attempt; }
    public void setAttempt(StudentTestAttempt attempt) { this.attempt = attempt; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public Integer getChoiceIndex() { return choiceIndex; }
    public void setChoiceIndex(Integer choiceIndex) { this.choiceIndex = choiceIndex; }
    public LocalDateTime getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(LocalDateTime answeredAt) { this.answeredAt = answeredAt; }
}
