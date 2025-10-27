package com.ExamSeure102.student.dto;

import java.util.List;

/**
 * DTO container for student exam flows.
 * (No Lombok; use nested static classes/records for simplicity.)
 */
public class ExamDTOs {

    // ---------- Test metadata sent to the student UI ----------
    public static class TestMeta {
        public Long id;
        public String testCode;
        public String name;
        public Integer durationMinutes;
        public long endsAtEpochMs;

        // Proctoring flags + limits
        public boolean faceVerificationEnabled;
        public Integer faceWarnBeforeAutoSubmit;

        public boolean objectDetectionEnabled;
        public Integer objectWarnBeforeAutoSubmit;

        public boolean antiTabSwitchEnabled;
        public boolean fullScreenLockEnabled;
        public Integer antiTabWarnBeforeAutoSubmit;

        public boolean audioAnomalyEnabled;
        public Integer audioWarnBeforeAutoSubmit;

        public boolean gazeDetectionEnabled;
        public Integer gazeWarnBeforeAutoSubmit;

        // ✅ NEW: multi-face
        public boolean multiFaceEnabled;
        public Integer multiFaceWarnBeforeAutoSubmit;

        public TestMeta() {}

        public TestMeta(Long id,
                        String testCode,
                        String name,
                        Integer durationMinutes,
                        long endsAtEpochMs,
                        boolean faceVerificationEnabled, Integer faceWarnBeforeAutoSubmit,
                        boolean objectDetectionEnabled, Integer objectWarnBeforeAutoSubmit,
                        boolean antiTabSwitchEnabled, boolean fullScreenLockEnabled, Integer antiTabWarnBeforeAutoSubmit,
                        boolean audioAnomalyEnabled, Integer audioWarnBeforeAutoSubmit,
                        boolean gazeDetectionEnabled, Integer gazeWarnBeforeAutoSubmit,
                        boolean multiFaceEnabled, Integer multiFaceWarnBeforeAutoSubmit) {
            this.id = id;
            this.testCode = testCode;
            this.name = name;
            this.durationMinutes = durationMinutes;
            this.endsAtEpochMs = endsAtEpochMs;

            this.faceVerificationEnabled = faceVerificationEnabled;
            this.faceWarnBeforeAutoSubmit = faceWarnBeforeAutoSubmit;

            this.objectDetectionEnabled = objectDetectionEnabled;
            this.objectWarnBeforeAutoSubmit = objectWarnBeforeAutoSubmit;

            this.antiTabSwitchEnabled = antiTabSwitchEnabled;
            this.fullScreenLockEnabled = fullScreenLockEnabled;
            this.antiTabWarnBeforeAutoSubmit = antiTabWarnBeforeAutoSubmit;

            this.audioAnomalyEnabled = audioAnomalyEnabled;
            this.audioWarnBeforeAutoSubmit = audioWarnBeforeAutoSubmit;

            this.gazeDetectionEnabled = gazeDetectionEnabled;
            this.gazeWarnBeforeAutoSubmit = gazeWarnBeforeAutoSubmit;

            this.multiFaceEnabled = multiFaceEnabled;
            this.multiFaceWarnBeforeAutoSubmit = multiFaceWarnBeforeAutoSubmit;
        }
    }

    // ---------- Paper payload ----------
    public static class PaperResponse {
        public Long attemptId;
        public TestMeta test;
        public List<QuestionDTO> questions;
        public List<AnswerDTO> answers;

        public PaperResponse() {}

        public PaperResponse(Long attemptId, TestMeta test, List<QuestionDTO> questions, List<AnswerDTO> answers) {
            this.attemptId = attemptId;
            this.test = test;
            this.questions = questions;
            this.answers = answers;
        }
    }

    public static class QuestionDTO {
        public Long id;
        public Integer idx;
        public String text;
        public Integer marks;
        public List<String> options;
        public Integer correctIndex; // optional for admin; omit for students if needed

        public QuestionDTO() {}

        public QuestionDTO(Long id, Integer idx, String text, Integer marks, List<String> options) {
            this.id = id;
            this.idx = idx;
            this.text = text;
            this.marks = marks;
            this.options = options;
        }

        public QuestionDTO(Long id, Integer idx, String text, Integer marks, List<String> options, Integer correctIndex) {
            this(id, idx, text, marks, options);
            this.correctIndex = correctIndex;
        }
    }

    public static class AnswerDTO {
        public Long questionId;
        public Integer choiceIndex;

        public AnswerDTO() {}
        public AnswerDTO(Long questionId, Integer choiceIndex) {
            this.questionId = questionId;
            this.choiceIndex = choiceIndex;
        }
    }

    public static class SaveAnswerRequest {
        private Long questionId;
        private Integer choiceIndex;

        public SaveAnswerRequest() {}
        public SaveAnswerRequest(Long questionId, Integer choiceIndex) {
            this.questionId = questionId;
            this.choiceIndex = choiceIndex;
        }

        public Long getQuestionId() { return questionId; }
        public Integer getChoiceIndex() { return choiceIndex; }
    }

    // ---------- Proctoring ----------
    public static class ProctorEventRequest {
        private String type;   // e.g., "TAB_SWITCH", "FULLSCREEN_EXIT", "VOICE", "GAZE_AWAY"
        private String message;

        public ProctorEventRequest() {}
        public ProctorEventRequest(String type, String message) {
            this.type = type; this.message = message;
        }

        public String getType() { return type; }
        public String getMessage() { return message; }
    }

    public static class ProctorResult {
        public boolean ok;
        public boolean warningAdded;
        public boolean autoSubmitted;
        public String message;

        public ProctorResult() {}
        public ProctorResult(boolean ok, boolean warningAdded, boolean autoSubmitted, String message) {
            this.ok = ok;
            this.warningAdded = warningAdded;
            this.autoSubmitted = autoSubmitted;
            this.message = message;
        }
    }

    // ---------- Submit ----------
    public static class SubmitResponse {
        public Long attemptId;
        public String status; // SUBMITTED or AUTO_SUBMITTED

        public SubmitResponse() {}
        public SubmitResponse(Long attemptId, String status) {
            this.attemptId = attemptId;
            this.status = status;
        }
    }
}
