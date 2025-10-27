package com.ExamSeure102.exam;

import com.ExamSeure102.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Represents the proctoring settings for a Test without Lombok.
 */
@Entity
@Table(name = "proctoring_setting")
public class ProctoringSetting extends BaseEntity {

    @OneToOne
    @JoinColumn(name = "test_id", unique = true, nullable = false)
    private Test test;

    private boolean faceVerification;
    private int faceWarnings;

    private boolean multiFace;
    private int multiFaceWarnings;

    private boolean audioAnomaly;
    private int audioWarnings;

    private boolean objectDetection;
    private int objectWarnings;

    private boolean antiTabFullscreen;
    private int tabWarnings;

    // =======================
    // Constructors
    // =======================
    public ProctoringSetting() {
    }

    public ProctoringSetting(Test test,
                             boolean faceVerification, int faceWarnings,
                             boolean multiFace, int multiFaceWarnings,
                             boolean audioAnomaly, int audioWarnings,
                             boolean objectDetection, int objectWarnings,
                             boolean antiTabFullscreen, int tabWarnings) {
        this.test = test;
        this.faceVerification = faceVerification;
        this.faceWarnings = faceWarnings;
        this.multiFace = multiFace;
        this.multiFaceWarnings = multiFaceWarnings;
        this.audioAnomaly = audioAnomaly;
        this.audioWarnings = audioWarnings;
        this.objectDetection = objectDetection;
        this.objectWarnings = objectWarnings;
        this.antiTabFullscreen = antiTabFullscreen;
        this.tabWarnings = tabWarnings;
    }

    // =======================
    // Getters & Setters
    // =======================
    public Test getTest() {
        return test;
    }

    public void setTest(Test test) {
        this.test = test;
    }

    public boolean isFaceVerification() {
        return faceVerification;
    }

    public void setFaceVerification(boolean faceVerification) {
        this.faceVerification = faceVerification;
    }

    public int getFaceWarnings() {
        return faceWarnings;
    }

    public void setFaceWarnings(int faceWarnings) {
        this.faceWarnings = faceWarnings;
    }

    public boolean isMultiFace() {
        return multiFace;
    }

    public void setMultiFace(boolean multiFace) {
        this.multiFace = multiFace;
    }

    public int getMultiFaceWarnings() {
        return multiFaceWarnings;
    }

    public void setMultiFaceWarnings(int multiFaceWarnings) {
        this.multiFaceWarnings = multiFaceWarnings;
    }

    public boolean isAudioAnomaly() {
        return audioAnomaly;
    }

    public void setAudioAnomaly(boolean audioAnomaly) {
        this.audioAnomaly = audioAnomaly;
    }

    public int getAudioWarnings() {
        return audioWarnings;
    }

    public void setAudioWarnings(int audioWarnings) {
        this.audioWarnings = audioWarnings;
    }

    public boolean isObjectDetection() {
        return objectDetection;
    }

    public void setObjectDetection(boolean objectDetection) {
        this.objectDetection = objectDetection;
    }

    public int getObjectWarnings() {
        return objectWarnings;
    }

    public void setObjectWarnings(int objectWarnings) {
        this.objectWarnings = objectWarnings;
    }

    public boolean isAntiTabFullscreen() {
        return antiTabFullscreen;
    }

    public void setAntiTabFullscreen(boolean antiTabFullscreen) {
        this.antiTabFullscreen = antiTabFullscreen;
    }

    public int getTabWarnings() {
        return tabWarnings;
    }

    public void setTabWarnings(int tabWarnings) {
        this.tabWarnings = tabWarnings;
    }

    // =======================
    // Builder (manual)
    // =======================
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Test test;
        private boolean faceVerification;
        private int faceWarnings;
        private boolean multiFace;
        private int multiFaceWarnings;
        private boolean audioAnomaly;
        private int audioWarnings;
        private boolean objectDetection;
        private int objectWarnings;
        private boolean antiTabFullscreen;
        private int tabWarnings;

        public Builder test(Test test) {
            this.test = test;
            return this;
        }

        public Builder faceVerification(boolean faceVerification) {
            this.faceVerification = faceVerification;
            return this;
        }

        public Builder faceWarnings(int faceWarnings) {
            this.faceWarnings = faceWarnings;
            return this;
        }

        public Builder multiFace(boolean multiFace) {
            this.multiFace = multiFace;
            return this;
        }

        public Builder multiFaceWarnings(int multiFaceWarnings) {
            this.multiFaceWarnings = multiFaceWarnings;
            return this;
        }

        public Builder audioAnomaly(boolean audioAnomaly) {
            this.audioAnomaly = audioAnomaly;
            return this;
        }

        public Builder audioWarnings(int audioWarnings) {
            this.audioWarnings = audioWarnings;
            return this;
        }

        public Builder objectDetection(boolean objectDetection) {
            this.objectDetection = objectDetection;
            return this;
        }

        public Builder objectWarnings(int objectWarnings) {
            this.objectWarnings = objectWarnings;
            return this;
        }

        public Builder antiTabFullscreen(boolean antiTabFullscreen) {
            this.antiTabFullscreen = antiTabFullscreen;
            return this;
        }

        public Builder tabWarnings(int tabWarnings) {
            this.tabWarnings = tabWarnings;
            return this;
        }

        public ProctoringSetting build() {
            return new ProctoringSetting(
                    test,
                    faceVerification, faceWarnings,
                    multiFace, multiFaceWarnings,
                    audioAnomaly, audioWarnings,
                    objectDetection, objectWarnings,
                    antiTabFullscreen, tabWarnings
            );
        }
    }
}
