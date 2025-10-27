package com.ExamSeure102.exam;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "question_option")
public class QuestionOption extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;
    @Column(name = "opt_index", nullable = false)
    private int optIndex;

    @Column(nullable = false, length = 1000)
    private String text;

    public QuestionOption() {}

    public QuestionOption(Question question, int optIndex, String text) {
        this.question = question;
        this.optIndex = optIndex;
        this.text = text;
    }

    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }

    public int getOptIndex() { return optIndex; }
    public void setOptIndex(int optIndex) { this.optIndex = optIndex; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
