package com.ExamSeure102.exam;


import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;


@Entity
@Table(name = "option_choice_b")
public class OptionChoiceB extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    // OptionChoice.java (change the body field)
    @Column(columnDefinition = "TEXT", nullable = false)
    private String body;


    @Column(nullable = false)
    private boolean correct = false;

    // =======================
    // Constructors
    // =======================
    public OptionChoiceB() {
    }



    public OptionChoiceB(Question question, String body, boolean correct) {
        this.question = question;
        this.body = body;
        this.correct = correct;
    }

    // =======================
    // Getters & Setters
    // =======================
    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }

    // =======================
    // Builder (manual)
    // =======================
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Question question;
        private String body;
        private boolean correct = false;

        public Builder question(Question question) {
            this.question = question;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder correct(boolean correct) {
            this.correct = correct;
            return this;
        }

        public OptionChoiceB build() {
            return new OptionChoiceB(question, body, correct);
        }
    }
}
