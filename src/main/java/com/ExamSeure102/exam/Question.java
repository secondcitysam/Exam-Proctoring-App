package com.ExamSeure102.exam;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Extends your existing Question:
 * - keeps body (text) and idx (order)
 * - adds correctIndex
 * - adds options (QuestionOption list)
 */
@Entity
@Table(
        name = "question",
        uniqueConstraints = @UniqueConstraint(name = "uk_question_test_idx", columnNames = {"test_id", "idx"})
)
public class Question extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "test_id")
    private Test test;

    @Lob
    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private int marks = 1;

    @Column(nullable = false)
    private int idx; // order

    @Column(name = "correct_index", nullable = false)
    private int correctIndex = 0;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("optIndex ASC")
    private List<QuestionOption> options = new ArrayList<>();

    public Question() {}

    public Question(Test test, String body, int marks, int idx) {
        this.test = test;
        this.body = body;
        this.marks = marks;
        this.idx = idx;
    }

    // Getters & Setters
    public Test getTest() { return test; }
    public void setTest(Test test) { this.test = test; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public int getMarks() { return marks; }
    public void setMarks(int marks) { this.marks = marks; }

    public int getIdx() { return idx; }
    public void setIdx(int idx) { this.idx = idx; }

    public int getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }

    public List<QuestionOption> getOptions() { return options; }

    public void setOptions(List<QuestionOption> opts) {
        this.options.clear();
        if (opts != null) {
            for (QuestionOption o : opts) {
                o.setQuestion(this);  // VERY IMPORTANT
                this.options.add(o);
            }
        }
    }
    // Convenience
    public void replaceOptions(List<String> newOptions) {
        this.options.clear();
        for (int i = 0; i < newOptions.size(); i++) {
            QuestionOption o = new QuestionOption(this, i, newOptions.get(i));
            this.options.add(o);
        }
    }

    public List<String> getOptionsAsTextList() {
        return this.options.stream()
                .sorted(Comparator.comparingInt(QuestionOption::getOptIndex))
                .map(QuestionOption::getText)
                .toList();
    }

    // Builder (unchanged)
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Test test;
        private String body;
        private int marks = 1;
        private int idx;

        public Builder test(Test test) { this.test = test; return this; }
        public Builder body(String body) { this.body = body; return this; }
        public Builder marks(int marks) { this.marks = marks; return this; }
        public Builder idx(int idx) { this.idx = idx; return this; }

        public Question build() { return new Question(test, body, marks, idx); }
    }
}
