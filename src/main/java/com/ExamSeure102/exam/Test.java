package com.ExamSeure102.exam;

import com.ExamSeure102.common.BaseEntity;
import com.ExamSeure102.org.Subject;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Test with embedded proctoring settings (no Lombok).
 */
@Entity
@Table(name = "test")
public class Test extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(nullable = false, unique = true)
    private String testCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false)
    private Integer passingMarks;

    // ====== Proctoring settings ======

    @Column(nullable = false)
    private boolean faceVerificationEnabled = false;

    @Column(nullable = false)
    private Integer faceWarnBeforeAutoSubmit = 0;

    @Column(nullable = false)
    private boolean multiFaceEnabled = false;

    @Column(nullable = false)
    private Integer multiFaceWarnBeforeAutoSubmit = 0;

    @Column(nullable = false)
    private boolean audioAnomalyEnabled = false;

    @Column(nullable = false)
    private Integer audioWarnBeforeAutoSubmit = 0;

    @Column(nullable = false)
    private boolean gazeDetectionEnabled = false;

    @Column(nullable = false)
    private Integer gazeWarnBeforeAutoSubmit = 0;

    @Column(nullable = false)
    private boolean objectDetectionEnabled = false;

    @Column(nullable = false)
    private Integer objectWarnBeforeAutoSubmit = 0;

    @Column(nullable = false)
    private boolean antiTabSwitchEnabled = false;

    @Column(nullable = false)
    private boolean fullScreenLockEnabled = false;

    @Column(nullable = false)
    private Integer antiTabWarnBeforeAutoSubmit = 0;

    // Lock/publish state for questions
    @Column(nullable = false)
    private boolean questionsLocked = false;

    // Relations
    @OneToMany(mappedBy = "test", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<Question> questions = new ArrayList<>();

    public Test() {}

    public Test(Subject subject,
                String testCode,
                String name,
                LocalDateTime startTime,
                Integer durationMinutes,
                Integer passingMarks,
                boolean faceVerificationEnabled,
                Integer faceWarnBeforeAutoSubmit,
                boolean multiFaceEnabled,
                Integer multiFaceWarnBeforeAutoSubmit,
                boolean audioAnomalyEnabled,
                Integer audioWarnBeforeAutoSubmit,
                boolean gazeDetectionEnabled,
                Integer gazeWarnBeforeAutoSubmit,
                boolean objectDetectionEnabled,
                Integer objectWarnBeforeAutoSubmit,
                boolean antiTabSwitchEnabled,
                boolean fullScreenLockEnabled,
                Integer antiTabWarnBeforeAutoSubmit,
                boolean questionsLocked) {
        this.subject = subject;
        this.testCode = testCode;
        this.name = name;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
        this.passingMarks = passingMarks;
        this.faceVerificationEnabled = faceVerificationEnabled;
        this.faceWarnBeforeAutoSubmit = faceWarnBeforeAutoSubmit;
        this.multiFaceEnabled = multiFaceEnabled;
        this.multiFaceWarnBeforeAutoSubmit = multiFaceWarnBeforeAutoSubmit;
        this.audioAnomalyEnabled = audioAnomalyEnabled;
        this.audioWarnBeforeAutoSubmit = audioWarnBeforeAutoSubmit;
        this.gazeDetectionEnabled = gazeDetectionEnabled;
        this.gazeWarnBeforeAutoSubmit = gazeWarnBeforeAutoSubmit;
        this.objectDetectionEnabled = objectDetectionEnabled;
        this.objectWarnBeforeAutoSubmit = objectWarnBeforeAutoSubmit;
        this.antiTabSwitchEnabled = antiTabSwitchEnabled;
        this.fullScreenLockEnabled = fullScreenLockEnabled;
        this.antiTabWarnBeforeAutoSubmit = antiTabWarnBeforeAutoSubmit;
        this.questionsLocked = questionsLocked;
    }

    // Getters & setters

    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }

    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public Integer getPassingMarks() { return passingMarks; }
    public void setPassingMarks(Integer passingMarks) { this.passingMarks = passingMarks; }

    public boolean isFaceVerificationEnabled() { return faceVerificationEnabled; }
    public void setFaceVerificationEnabled(boolean faceVerificationEnabled) { this.faceVerificationEnabled = faceVerificationEnabled; }

    public Integer getFaceWarnBeforeAutoSubmit() { return faceWarnBeforeAutoSubmit; }
    public void setFaceWarnBeforeAutoSubmit(Integer faceWarnBeforeAutoSubmit) { this.faceWarnBeforeAutoSubmit = faceWarnBeforeAutoSubmit; }

    public boolean isMultiFaceEnabled() { return multiFaceEnabled; }
    public void setMultiFaceEnabled(boolean multiFaceEnabled) { this.multiFaceEnabled = multiFaceEnabled; }

    public Integer getMultiFaceWarnBeforeAutoSubmit() { return multiFaceWarnBeforeAutoSubmit; }
    public void setMultiFaceWarnBeforeAutoSubmit(Integer multiFaceWarnBeforeAutoSubmit) { this.multiFaceWarnBeforeAutoSubmit = multiFaceWarnBeforeAutoSubmit; }

    public boolean isAudioAnomalyEnabled() { return audioAnomalyEnabled; }
    public void setAudioAnomalyEnabled(boolean audioAnomalyEnabled) { this.audioAnomalyEnabled = audioAnomalyEnabled; }

    public Integer getAudioWarnBeforeAutoSubmit() { return audioWarnBeforeAutoSubmit; }
    public void setAudioWarnBeforeAutoSubmit(Integer audioWarnBeforeAutoSubmit) { this.audioWarnBeforeAutoSubmit = audioWarnBeforeAutoSubmit; }

    public boolean isGazeDetectionEnabled() { return gazeDetectionEnabled; }
    public void setGazeDetectionEnabled(boolean gazeDetectionEnabled) { this.gazeDetectionEnabled = gazeDetectionEnabled; }

    public Integer getGazeWarnBeforeAutoSubmit() { return gazeWarnBeforeAutoSubmit; }
    public void setGazeWarnBeforeAutoSubmit(Integer gazeWarnBeforeAutoSubmit) { this.gazeWarnBeforeAutoSubmit = gazeWarnBeforeAutoSubmit; }

    public boolean isObjectDetectionEnabled() { return objectDetectionEnabled; }
    public void setObjectDetectionEnabled(boolean objectDetectionEnabled) { this.objectDetectionEnabled = objectDetectionEnabled; }

    public Integer getObjectWarnBeforeAutoSubmit() { return objectWarnBeforeAutoSubmit; }
    public void setObjectWarnBeforeAutoSubmit(Integer objectWarnBeforeAutoSubmit) { this.objectWarnBeforeAutoSubmit = objectWarnBeforeAutoSubmit; }

    public boolean isAntiTabSwitchEnabled() { return antiTabSwitchEnabled; }
    public void setAntiTabSwitchEnabled(boolean antiTabSwitchEnabled) { this.antiTabSwitchEnabled = antiTabSwitchEnabled; }

    public boolean isFullScreenLockEnabled() { return fullScreenLockEnabled; }
    public void setFullScreenLockEnabled(boolean fullScreenLockEnabled) { this.fullScreenLockEnabled = fullScreenLockEnabled; }

    public Integer getAntiTabWarnBeforeAutoSubmit() { return antiTabWarnBeforeAutoSubmit; }
    public void setAntiTabWarnBeforeAutoSubmit(Integer antiTabWarnBeforeAutoSubmit) { this.antiTabWarnBeforeAutoSubmit = antiTabWarnBeforeAutoSubmit; }

    public boolean isQuestionsLocked() { return questionsLocked; }
    public void setQuestionsLocked(boolean questionsLocked) { this.questionsLocked = questionsLocked; }

    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }

    // Builder

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Subject subject;
        private String testCode;
        private String name;
        private LocalDateTime startTime;
        private Integer durationMinutes;
        private Integer passingMarks;
        private boolean faceVerificationEnabled = false;
        private Integer faceWarnBeforeAutoSubmit = 0;
        private boolean multiFaceEnabled = false;
        private Integer multiFaceWarnBeforeAutoSubmit = 0;
        private boolean audioAnomalyEnabled = false;
        private Integer audioWarnBeforeAutoSubmit = 0;
        private boolean gazeDetectionEnabled = false;
        private Integer gazeWarnBeforeAutoSubmit = 0;
        private boolean objectDetectionEnabled = false;
        private Integer objectWarnBeforeAutoSubmit = 0;
        private boolean antiTabSwitchEnabled = false;
        private boolean fullScreenLockEnabled = false;
        private Integer antiTabWarnBeforeAutoSubmit = 0;
        private boolean questionsLocked = false;

        public Builder subject(Subject subject) { this.subject = subject; return this; }
        public Builder testCode(String testCode) { this.testCode = testCode; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder startTime(LocalDateTime startTime) { this.startTime = startTime; return this; }
        public Builder durationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; return this; }
        public Builder passingMarks(Integer passingMarks) { this.passingMarks = passingMarks; return this; }
        public Builder faceVerificationEnabled(boolean val) { this.faceVerificationEnabled = val; return this; }
        public Builder faceWarnBeforeAutoSubmit(Integer val) { this.faceWarnBeforeAutoSubmit = val; return this; }
        public Builder multiFaceEnabled(boolean val) { this.multiFaceEnabled = val; return this; }
        public Builder multiFaceWarnBeforeAutoSubmit(Integer val) { this.multiFaceWarnBeforeAutoSubmit = val; return this; }
        public Builder audioAnomalyEnabled(boolean val) { this.audioAnomalyEnabled = val; return this; }
        public Builder audioWarnBeforeAutoSubmit(Integer val) { this.audioWarnBeforeAutoSubmit = val; return this; }
        public Builder gazeDetectionEnabled(boolean val) { this.gazeDetectionEnabled = val; return this; }
        public Builder gazeWarnBeforeAutoSubmit(Integer val) { this.gazeWarnBeforeAutoSubmit = val; return this; }
        public Builder objectDetectionEnabled(boolean val) { this.objectDetectionEnabled = val; return this; }
        public Builder objectWarnBeforeAutoSubmit(Integer val) { this.objectWarnBeforeAutoSubmit = val; return this; }
        public Builder antiTabSwitchEnabled(boolean val) { this.antiTabSwitchEnabled = val; return this; }
        public Builder fullScreenLockEnabled(boolean val) { this.fullScreenLockEnabled = val; return this; }
        public Builder antiTabWarnBeforeAutoSubmit(Integer val) { this.antiTabWarnBeforeAutoSubmit = val; return this; }
        public Builder questionsLocked(boolean val) { this.questionsLocked = val; return this; }

        public Test build() {
            return new Test(
                    subject, testCode, name, startTime, durationMinutes, passingMarks,
                    faceVerificationEnabled, faceWarnBeforeAutoSubmit,
                    multiFaceEnabled, multiFaceWarnBeforeAutoSubmit,
                    audioAnomalyEnabled, audioWarnBeforeAutoSubmit,
                    gazeDetectionEnabled, gazeWarnBeforeAutoSubmit,
                    objectDetectionEnabled, objectWarnBeforeAutoSubmit,
                    antiTabSwitchEnabled, fullScreenLockEnabled, antiTabWarnBeforeAutoSubmit,
                    questionsLocked
            );
        }
    }
}
