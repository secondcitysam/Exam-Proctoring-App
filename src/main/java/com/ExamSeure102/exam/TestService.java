package com.ExamSeure102.exam;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.auth.AppUserRepository;
import com.ExamSeure102.auth.SecurityUtils;
import com.ExamSeure102.exam.dto.QuestionDTOs;
import com.ExamSeure102.exam.dto.TestDTOs.CreateTestRequest;
import com.ExamSeure102.exam.dto.TestDTOs.TestResponse;
import com.ExamSeure102.exam.dto.TestDTOs.UpdateTestRequest;
import com.ExamSeure102.org.CollegeRepository;
import com.ExamSeure102.org.Subject;
import com.ExamSeure102.org.SubjectRepository;
import com.ExamSeure102.student.StudentTestAttemptRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TestService {

    private final TestRepository tests;
    private final SubjectRepository subjects;
    private final CollegeRepository colleges;
    private final AppUserRepository users;
    private final QuestionRepository questionRepository;
    private final StudentTestAttemptRepository attempts;


    private static final Logger log = LoggerFactory.getLogger(TestService.class);


    // ========= Helpers =========

    private Long requireAdminCollegeId() {
        AppUser current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "ADMIN")) {
            throw new SecurityException("Only admins can manage tests");
        }
        var college = colleges.findByAdmin_Id(current.getId())
                .orElseThrow(() -> new IllegalStateException("Admin has not registered a college yet (complete step-2)"));
        return college.getId();
    }

    private Test requireTestInMyCollege(Long testId) {
        Long collegeId = requireAdminCollegeId();
        Test t = tests.findById(testId).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Test is outside your college");
        }
        return t;
    }

    private static LocalDateTime parse(String iso) {
        try {
            return LocalDateTime.parse(iso);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("startTime must be ISO-8601, e.g. 2025-10-04T10:30:00");
        }
    }

    private static TestResponse toDTO(Test t) {
        return new TestResponse(
                t.getId(),
                t.getSubject().getId(),
                t.getTestCode(),
                t.getName(),
                t.getStartTime().toString(),
                t.getDurationMinutes(),
                t.getPassingMarks()
        );
    }

    // ========= Proctoring =========

    public QuestionDTOs.ProctoringSettingsResponse getProctoring(Long testId) {
        Test t = requireTestInMyCollege(testId);
        return new QuestionDTOs.ProctoringSettingsResponse(
                t.isFaceVerificationEnabled(), t.getFaceWarnBeforeAutoSubmit(),
                t.isMultiFaceEnabled(), t.getMultiFaceWarnBeforeAutoSubmit(),
                t.isAudioAnomalyEnabled(), t.getAudioWarnBeforeAutoSubmit(),
                t.isObjectDetectionEnabled(), t.getObjectWarnBeforeAutoSubmit(),
                t.isAntiTabSwitchEnabled(), t.isFullScreenLockEnabled(),
                t.getAntiTabWarnBeforeAutoSubmit()
        );
    }

    @Transactional
    public QuestionDTOs.ProctoringSettingsResponse updateProctoring(
            Long testId,
            QuestionDTOs.@Valid UpdateProctoringSettingsRequest req
    ) {
        Test t = requireTestInMyCollege(testId);

        t.setFaceVerificationEnabled(req.faceVerificationEnabled());
        t.setFaceWarnBeforeAutoSubmit(req.faceWarnBeforeAutoSubmit());

        t.setMultiFaceEnabled(req.multiFaceEnabled());
        t.setMultiFaceWarnBeforeAutoSubmit(req.multiFaceWarnBeforeAutoSubmit());

        t.setAudioAnomalyEnabled(req.audioAnomalyEnabled());
        t.setAudioWarnBeforeAutoSubmit(req.audioWarnBeforeAutoSubmit());

        t.setObjectDetectionEnabled(req.objectDetectionEnabled());
        t.setObjectWarnBeforeAutoSubmit(req.objectWarnBeforeAutoSubmit());

        t.setAntiTabSwitchEnabled(req.antiTabSwitchEnabled());
        t.setFullScreenLockEnabled(req.fullScreenLockEnabled());
        t.setAntiTabWarnBeforeAutoSubmit(req.antiTabWarnBeforeAutoSubmit());

        tests.save(t);
        return getProctoring(testId);
    }

    // ========= CRUD for Tests =========

    /** List tests for the admin’s college; optional filter by subjectId. */
    public List<TestResponse> list(Long subjectId) {
        Long collegeId = requireAdminCollegeId();
        List<Test> list;
        if (subjectId != null) {
            var s = subjects.findById(subjectId)
                    .orElseThrow(() -> new EntityNotFoundException("Subject not found"));
            if (!s.getDepartment().getCollege().getId().equals(collegeId)) {
                throw new SecurityException("Subject does not belong to your college");
            }
            list = tests.findBySubjectId(subjectId);
        } else {
            list = tests.findBySubject_Department_College_Id(collegeId);
        }
        return list.stream().map(TestService::toDTO).toList();
    }

    @Transactional
    public TestResponse create(CreateTestRequest req) {
        Long collegeId = requireAdminCollegeId();

        Subject s = subjects.findById(req.subjectId())
                .orElseThrow(() -> new EntityNotFoundException("Subject not found"));

        if (!s.getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot create test for a subject outside your college");
        }

        if (tests.existsByTestCode(req.testCode())) {
            throw new IllegalArgumentException("Test code already exists");
        }

        var t = Test.builder()
                .subject(s)
                .testCode(req.testCode().trim())
                .name(req.name().trim())
                .startTime(parse(req.startTime()))
                .durationMinutes(req.durationMinutes())
                .passingMarks(req.passingMarks())
                .build();

        t = tests.save(t);
        return toDTO(t);
    }

    @Transactional
    public TestResponse update(Long id, UpdateTestRequest req) {
        Long collegeId = requireAdminCollegeId();

        var t = tests.findById(id).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot modify a test outside your college");
        }

        t.setName(req.name().trim());
        t.setStartTime(parse(req.startTime()));
        t.setDurationMinutes(req.durationMinutes());
        t.setPassingMarks(req.passingMarks());

        t = tests.save(t);
        return toDTO(t);
    }

    /**
     * Safe delete:
     * - If attempts exist, return HTTP 409 Conflict with a clear message.
     * - Otherwise delete (questions/options will be removed if your entity mappings have cascade+orphanRemoval).
     */
    @Transactional
    public void delete(Long id) {
        Long collegeId = requireAdminCollegeId();

        var t = tests.findById(id).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot delete a test outside your college");
        }

        long attemptCount = attempts.countByTest_Id(id);
        if (attemptCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete: attempts exist for this test"
            );
        }

        tests.delete(t);
    }

    // ========= Meta / Finalize / Validate =========

    public record TestMetaResponse(boolean questionsLocked, int questionCount, long attemptsCount) {}

    public TestMetaResponse getMeta(Long testId) {
        Test t = requireTestInMyCollege(testId);
        int count = (int) questionRepository.countByTestId(testId);
        long attemptsCount = attempts.countByTest_Id(testId);
        return new TestMetaResponse(t.isQuestionsLocked(), count, attemptsCount);
    }

    @Transactional
    public TestMetaResponse unfinalizeQuestions(Long testId) {
        Test t = requireTestInMyCollege(testId);
        t.setQuestionsLocked(false);
        tests.save(t);
        int count = (int) questionRepository.countByTestId(testId);
        long attemptsCount = attempts.countByTest_Id(testId);
        return new TestMetaResponse(false, count, attemptsCount);
    }

    // Validation DTOs
    public record ValidationIssue(String type, String message) {}
    public record ValidationResult(
            boolean ok,
            int questionCount,
            int totalMarks,
            int passingMarks,
            java.util.List<ValidationIssue> issues
    ) {}

    /**
     * Extract trimmed, non-empty option texts from a Question's options list.
     * Works for both List<QuestionOption> (with getText()) and legacy List<String>.
     */
    private static java.util.List<String> extractCleanOptionTexts(Question q) {
        var options = q.getOptions();
        if (options == null) return java.util.List.of();

        java.util.List<String> out = new java.util.ArrayList<>();

        // Iterate as Objects to allow instanceof checks for both String and QuestionOption
        for (Object opt : (java.util.List<?>) options) {
            if (opt == null) continue;

            String text;
            if (opt instanceof QuestionOption qo) {
                text = qo.getText();
            } else if (opt instanceof String s) {
                text = s;
            } else {
                // Fallback for any unexpected type
                text = String.valueOf(opt);
            }

            if (text != null) {
                text = text.trim();
                if (!text.isEmpty()) out.add(text);
            }
        }

        return out;
    }

    /** Validate questions and options; runs inside a read-only transaction to keep lazy collections open. */
// src/main/java/com/ExamSeure102/exam/TestService.java (inside the class)

    private static String getOptionTextSafe(Object opt) {
        if (opt == null) return null;
        try {
            // Try common getters without depending on your exact field name
            var m = opt.getClass().getMethod("getText");
            Object v = m.invoke(opt);
            return v == null ? null : v.toString();
        } catch (NoSuchMethodException ignored) {}
        catch (Exception e) {log.debug("getText() reflect fail: {}", e.toString());}

        try {
            var m = opt.getClass().getMethod("getValue");
            Object v = m.invoke(opt);
            return v == null ? null : v.toString();
        } catch (NoSuchMethodException ignored) {}
        catch (Exception e) {log.debug("getValue() reflect fail: {}", e.toString());}

        // Fallback: toString()
        return opt.toString();
    }

    /** Validate questions using eager fetch; tolerate 0-based or 1-based correctIndex. */
    public ValidationResult validateQuestions(Long testId) {
        Test t = requireTestInMyCollege(testId);
        log.debug("==== VALIDATE testId={} testCode={} passingMarks={} ====",
                t.getId(), t.getTestCode(), t.getPassingMarks());

        var qs = questionRepository.findWithOptionsByTestIdOrderByIdxAsc(testId);
        log.debug("Fetched {} questions (eager with options)", qs.size());

        java.util.List<ValidationIssue> issues = new java.util.ArrayList<>();

        if (qs.isEmpty()) {
            issues.add(new ValidationIssue("NO_QUESTIONS", "There must be at least one question."));
        }

        int totalMarks = 0;

        for (int i = 0; i < qs.size(); i++) {
            var q = qs.get(i);

            // Basic info
            log.debug("-- Q#{} id={} idx={} marks={} text='{}'",
                    (i + 1), q.getId(), q.getIdx(), q.getMarks(),q.getBody());



            totalMarks += Math.max(q.getMarks(), 0);

            if (q.getMarks() < 1) {
                issues.add(new ValidationIssue("LOW_MARKS", "Question #" + (i + 1) + " has marks < 1."));
            }

            // Extract non-blank option texts
            var ents = q.getOptions(); // List<QuestionOption>
            int rawCount = (ents == null ? 0 : ents.size());
            log.debug("   raw options count = {}", rawCount);

            java.util.List<String> texts = new java.util.ArrayList<>();
            if (ents != null) {
                for (int k = 0; k < ents.size(); k++) {
                    var e = ents.get(k);
                    String txt = getOptionTextSafe(e);
                    String before = txt;
                    if (txt != null) {
                        txt = txt.trim();
                    }
                    boolean keep = (txt != null && !txt.isEmpty());
                    log.debug("     opt[{}]: raw='{}' -> trimmed='{}' -> keep={}", k, before, txt, keep);
                    if (keep) texts.add(txt);
                }
            }

            log.debug("   cleaned option texts ({}): {}", texts.size(), texts);

//            if (texts.size() < 2) {
//                issues.add(new ValidationIssue(
//                        "OPTIONS_FEW",
//                        "Question #" + (i + 1) + " must have at least 2 options."
//                ));
//            }

            // Handle correctIndex as either 0-based or 1-based (some UIs store 1-based)
            int ciStored = q.getCorrectIndex();
            log.debug("   stored correctIndex = {}", ciStored);

            boolean indexOk = false;

            Integer chosenIdxZeroBased = null;

            // Try 0-based
            if (ciStored >= 0 && ciStored < rawCount) {
                chosenIdxZeroBased = ciStored;
                indexOk = chosenIdxZeroBased < texts.size(); // ensure text exists/non-blank
                log.debug("   interpreting as 0-based -> chosenIdxZeroBased={}, ok={}",
                        chosenIdxZeroBased, indexOk);
            }

            // Try 1-based, if 0-based interpretation failed
            if (!indexOk) {
                int z = ciStored - 1;
                if (z >= 0 && z < rawCount) {
                    chosenIdxZeroBased = z;
                    indexOk = chosenIdxZeroBased < texts.size();
                    log.debug("   interpreting as 1-based -> chosenIdxZeroBased={}, ok={}",
                            chosenIdxZeroBased, indexOk);
                }
            }

            if (!indexOk) {
                issues.add(new ValidationIssue(
                        "CORRECT_INDEX",
                        "Question #" + (i + 1) + " has an invalid correct option index."
                ));
            } else {
                // For extra visibility show the chosen text if available
                String chosenText = (chosenIdxZeroBased != null && chosenIdxZeroBased < texts.size())
                        ? texts.get(chosenIdxZeroBased) : null;
                log.debug("   chosen option after interpretation: idx0={} text='{}'",
                        chosenIdxZeroBased, chosenText);
            }

        }



        if (totalMarks < t.getPassingMarks()) {
            issues.add(new ValidationIssue(
                    "LOW_TOTAL_MARKS",
                    "Total marks (" + totalMarks + ") must be ≥ passing marks (" + t.getPassingMarks() + ")."
            ));
        }

        boolean ok = issues.isEmpty();
        log.debug("VALIDATION RESULT ok={} totalMarks={} passingMarks={} questions={}",
                ok, totalMarks, t.getPassingMarks(), qs.size());
        if (!ok) {
            for (var is : issues) {
                log.debug("  issue: {} -> {}", is.type(), is.message());
            }
        }
        log.debug("==== END VALIDATE testId={} ====", t.getId());

        return new ValidationResult(ok, qs.size(), totalMarks, t.getPassingMarks(), issues);
    }


    @Transactional
    public TestMetaResponse finalizeQuestions(Long testId) {
        var result = validateQuestions(testId);
        if (!result.ok()) {
            throw new IllegalStateException("Cannot finalize: validation failed");
        }
        // If you wish to actually lock:
        // Test t = requireTestInMyCollege(testId);
        // t.setQuestionsLocked(true);
        // tests.save(t);

        int count = result.questionCount();
        long attemptsCount = attempts.countByTest_Id(testId);
        return new TestMetaResponse(false /* or true if locked */, count, attemptsCount);
    }
}
