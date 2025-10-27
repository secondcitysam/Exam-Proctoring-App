package com.ExamSeure102.attempt;

import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.exam.OptionChoiceB;
import com.ExamSeure102.exam.Question;
import com.ExamSeure102.student.StudentTestAttempt;
import jakarta.persistence.*;

/**
 * Represents an answer submitted by a student during a test attempt, without Lombok.
 */
@Entity
@Table(
        name = "attempt_answer",
        uniqueConstraints = @UniqueConstraint(name = "uk_attempt_question", columnNames = {"attempt_id", "question_id"})
)
public class AttemptAnswer extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "attempt_id")
    private StudentTestAttempt attempt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    @ManyToOne
    @JoinColumn(name = "selected_option_id")
    private OptionChoiceB selectedOption;

    private Boolean isCorrect;

    // =======================
    // Constructors
    // =======================
    public AttemptAnswer() {
    }

    public AttemptAnswer(StudentTestAttempt attempt, Question question, OptionChoiceB selectedOption, Boolean isCorrect) {
        this.attempt = attempt;
        this.question = question;
        this.selectedOption = selectedOption;
        this.isCorrect = isCorrect;
    }

    // =======================
    // Getters & Setters
    // =======================
    public StudentTestAttempt getAttempt() {
        return attempt;
    }

    public void setAttempt(StudentTestAttempt attempt) {
        this.attempt = attempt;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public OptionChoiceB getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(OptionChoiceB selectedOption) {
        this.selectedOption = selectedOption;
    }

    public Boolean getIsCorrect() {
        return isCorrect;
    }

    public void setIsCorrect(Boolean isCorrect) {
        this.isCorrect = isCorrect;
    }

    // =======================
    // Builder (manual)
    // =======================
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private StudentTestAttempt attempt;
        private Question question;
        private OptionChoiceB selectedOption;
        private Boolean isCorrect;

        public Builder attempt(StudentTestAttempt attempt) {
            this.attempt = attempt;
            return this;
        }

        public Builder question(Question question) {
            this.question = question;
            return this;
        }

        public Builder selectedOption(OptionChoiceB selectedOption) {
            this.selectedOption = selectedOption;
            return this;
        }

        public Builder isCorrect(Boolean isCorrect) {
            this.isCorrect = isCorrect;
            return this;
        }

        public AttemptAnswer build() {
            return new AttemptAnswer(attempt, question, selectedOption, isCorrect);
        }
    }
}
