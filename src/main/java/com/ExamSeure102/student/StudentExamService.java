package com.ExamSeure102.student;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.auth.AppUserRepository;
import com.ExamSeure102.auth.SecurityUtils;
import com.ExamSeure102.config.AppProperties;
import com.ExamSeure102.exam.*;
import com.ExamSeure102.student.StudentTestAttempt.Status;
import com.ExamSeure102.student.dto.ExamDTOs;
import com.ExamSeure102.student.dto.StudentDTOs.FaceVerifyResponse;
import com.ExamSeure102.student.dto.StudentDTOs.StartExamResponse;
import com.ExamSeure102.student.dto.StudentDTOs.UpcomingResponse;
import com.ExamSeure102.student.dto.StudentDTOs.UpcomingTest;
import com.ExamSeure102.student.face.FaceVerifier;
import com.ExamSeure102.student.face.MultiFaceDetector;
import com.ExamSeure102.student.object.ObjectDetector;
import com.ExamSeure102.util.Urls;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudentExamService {
    private final AppProperties appProps;
    private final AppUserRepository users;
    private final StudentProfileRepository profiles;
    private final TestRepository tests;
    private final StudentTestAttemptRepository attempts;
    private final StudentFaceVerificationRepository faceVerifications;
    private final FaceVerifier faceVerifier;
    private final QuestionRepository questions;
    private final QuestionOptionRepository questionOptions;
    private final StudentAnswerRepository answerRepo;
    private final StudentProctorEventRepository proctorRepo;
    private final ObjectDetector objectDetector;
    private final MultiFaceDetector multiFaceDetector;
    private final RestTemplate mlRestTemplate;

    @Value("${ml.base-url:http://localhost:8000}")
    private String mlBaseUrl;

    public StudentExamService(AppUserRepository users,
                              StudentProfileRepository profiles,
                              TestRepository tests,
                              StudentTestAttemptRepository attempts,
                              StudentFaceVerificationRepository faceVerifications,
                              FaceVerifier faceVerifier,
                              AppProperties appProps,
                              QuestionRepository questions,
                              QuestionOptionRepository questionOptions,
                              StudentAnswerRepository answerRepo,
                              StudentProctorEventRepository proctorRepo,
                              ObjectDetector objectDetector,
                              MultiFaceDetector multiFaceDetector,
                              RestTemplate mlRestTemplate) {
        this.users = users;
        this.profiles = profiles;
        this.tests = tests;
        this.attempts = attempts;
        this.faceVerifications = faceVerifications;
        this.faceVerifier = faceVerifier;
        this.appProps = appProps;
        this.questions = questions;
        this.questionOptions = questionOptions;
        this.answerRepo = answerRepo;
        this.proctorRepo = proctorRepo;
        this.objectDetector = objectDetector;
        this.multiFaceDetector = multiFaceDetector;
        this.mlRestTemplate = mlRestTemplate;
    }

    private AppUser requireStudent() {
        AppUser current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "STUDENT")) {
            throw new SecurityException("Only students can access this endpoint");
        }
        return current;
    }

    private StudentProfile requireProfile(AppUser user) {
        return profiles.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Complete student profile (signup step-2)"));
    }

    private LocalDateTime startDateTime(Test t) {
        return t.getStartTime();
    }

    private LocalDateTime endDateTime(Test t) {
        return startDateTime(t).plusMinutes(
                t.getDurationMinutes() == null ? 0 : t.getDurationMinutes()
        );
    }

    private String statusOf(Test t, LocalDateTime now) {
        var start = startDateTime(t);
        var end = endDateTime(t);
        if (now.isBefore(start)) return "UPCOMING";
        if (!now.isAfter(end)) return "ACTIVE";
        return "CLOSED";
    }

    // ===== Feature 1: Upcoming/Active exams for student's department =====
    public UpcomingResponse upcoming() {
        AppUser user = requireStudent();
        StudentProfile sp = requireProfile(user);

        LocalDateTime now = LocalDateTime.now();

        List<Test> list = tests.findAll();
        list = list.stream()
                .filter(t -> t.getSubject().getDepartment().getId().equals(sp.getDepartment().getId()))
                .sorted(Comparator.comparing(this::startDateTime))
                .toList();

        List<UpcomingTest> dto = list.stream().map(t -> {
            String st = statusOf(t, now);
            boolean canEnter = "ACTIVE".equals(st);

            LocalDateTime stDt = t.getStartTime();
            LocalDate date = stDt.toLocalDate();
            LocalTime time = stDt.toLocalTime();

            return new UpcomingTest(
                    t.getId(), t.getTestCode(), t.getName(),
                    date, time, t.getDurationMinutes(),
                    t.getSubject().getCourseCode(), t.getSubject().getName(),
                    t.getSubject().getDepartment().getCode(), t.getSubject().getDepartment().getName(),
                    st, canEnter
            );
        }).toList();

        return new UpcomingResponse(dto);
    }

    // ===== Feature 2a: Face verification =====
    @Transactional
    public void markFaceVerified(Long testId) {
        var user = requireStudent();
        var t = tests.findById(testId)
                .orElseThrow(() -> new EntityNotFoundException("Test not found"));

        var rec = faceVerifications.findByUser_IdAndTest_Id(user.getId(), t.getId())
                .orElseGet(StudentFaceVerification::new);

        rec.setUser(user);
        rec.setTest(t);
        rec.setVerified(true);
        rec.setScore(null);
        rec.setMessage("Verified by live pre-check");

        faceVerifications.saveAndFlush(rec);

        System.out.println("[FACE] markFaceVerified: user=" + user.getId()
                + " test=" + t.getId() + " recId=" + rec.getId());
    }

    @Transactional
    public FaceVerifyResponse verifyFace(Long testId, MultipartFile selfie) {
        AppUser user = requireStudent();
        StudentProfile sp = requireProfile(user);

        Test t = tests.findById(testId).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getId().equals(sp.getDepartment().getId())) {
            throw new SecurityException("Test is outside your department");
        }

        if (!t.isFaceVerificationEnabled()) {
            var rec = faceVerifications.findByUser_IdAndTest_Id(user.getId(), t.getId())
                    .orElseGet(StudentFaceVerification::new);
            rec.setUser(user);
            rec.setTest(t);
            rec.setVerified(true);
            rec.setScore(null);
            rec.setMessage("Face verification not required for this test");
            faceVerifications.save(rec);
            return new FaceVerifyResponse(true, null, rec.getMessage());
        }

        String refUrl = sp.getProfilePicUrl();
        refUrl = Urls.ensureAbsolute(refUrl, appProps.getPublicBaseUrl());

        var result = faceVerifier.verify(user, selfie, refUrl);

        var rec = faceVerifications.findByUser_IdAndTest_Id(user.getId(), t.getId())
                .orElseGet(StudentFaceVerification::new);
        rec.setUser(user);
        rec.setTest(t);
        rec.setVerified(result.verified());
        rec.setScore(result.score());
        rec.setMessage(result.message());
        faceVerifications.save(rec);

        return new FaceVerifyResponse(result.verified(), result.score(), result.message());
    }

    // ===== Feature 2b: Start exam =====
    @Transactional
    public StartExamResponse startExam(Long testId) {
        AppUser user = requireStudent();
        StudentProfile sp = requireProfile(user);

        Test t = tests.findById(testId).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getId().equals(sp.getDepartment().getId())) {
            throw new SecurityException("Test is outside your department");
        }

        // Only ACTIVE window can be (re)entered
        LocalDateTime now = LocalDateTime.now();
        String st = statusOf(t, now);
        if (!"ACTIVE".equals(st)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Test is not active currently");
        }

        // Face verification gate (if enabled)
        if (t.isFaceVerificationEnabled()) {
            var fv = faceVerifications.findByUser_IdAndTest_Id(user.getId(), t.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Face verification required before starting"));
            if (!fv.isVerified()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Face verification failed");
            }
        }

        var attempt = attempts.findByUser_IdAndTest_Id(user.getId(), t.getId()).orElse(null);

        if (attempt != null) {
            if (attempt.getStatus() == Status.SUBMITTED || attempt.getStatus() == Status.AUTO_SUBMITTED) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This exam has already been submitted. Re-entry is not allowed.");
            }
            if (attempt.getStatus() == Status.STARTED) {
                return new StartExamResponse(attempt.getId(), attempt.getStatus().name());
            }
            if (attempt.getStatus() == Status.CREATED || attempt.getStatus() == null) {
                attempt.setStatus(Status.STARTED);
                attempt.setStartedAt(LocalDateTime.now());
                attempts.save(attempt);
                return new StartExamResponse(attempt.getId(), attempt.getStatus().name());
            }
        }

        var newAttempt = new StudentTestAttempt();
        newAttempt.setUser(user);
        newAttempt.setTest(t);
        newAttempt.setStatus(Status.STARTED);
        newAttempt.setStartedAt(LocalDateTime.now());
        attempts.save(newAttempt);

        return new StartExamResponse(newAttempt.getId(), newAttempt.getStatus().name());
    }

    private StudentTestAttempt requireAttempt(Long attemptId, AppUser user) {
        var a = attempts.findById(attemptId).orElseThrow(() -> new EntityNotFoundException("Attempt not found"));
        if (!a.getUser().getId().equals(user.getId())) throw new SecurityException("Not your attempt");
        if (a.getStatus() == StudentTestAttempt.Status.SUBMITTED || a.getStatus() == StudentTestAttempt.Status.AUTO_SUBMITTED)
            throw new IllegalStateException("Attempt already submitted");
        return a;
    }

    @Transactional
    public ExamDTOs.PaperResponse paper(Long testId) {
        AppUser user = requireStudent();
        StudentProfile sp = requireProfile(user);

        Test t = tests.findById(testId).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getId().equals(sp.getDepartment().getId()))
            throw new SecurityException("Test is outside your department");

        var attempt = attempts.findByUser_IdAndTest_Id(user.getId(), t.getId())
                .orElseThrow(() -> new IllegalStateException("Start exam first"));
        if (attempt.getStatus() == Status.SUBMITTED || attempt.getStatus() == Status.AUTO_SUBMITTED) {
            throw new IllegalStateException("This exam has already been submitted. Re-entry is not allowed.");
        }

        var qs = questions.findByTestIdOrderByIdxAsc(t.getId());

        var qdto = new ArrayList<ExamDTOs.QuestionDTO>();
        for (Question q : qs) {
            var opts = questionOptions.findByQuestion_IdOrderByOptIndexAsc(q.getId())
                    .stream().map(QuestionOption::getText).toList();
            qdto.add(new ExamDTOs.QuestionDTO(q.getId(), q.getIdx(), q.getBody(), q.getMarks(), opts));
        }

        var adto = answerRepo.findByAttempt_Id(attempt.getId()).stream()
                .map(a -> new ExamDTOs.AnswerDTO(a.getQuestion().getId(), a.getChoiceIndex()))
                .toList();

        long endsAtMs = t.getStartTime()
                .plusMinutes(t.getDurationMinutes() == null ? 0 : t.getDurationMinutes())
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        // ✅ Include multi-face flags & limits so UI can enforce admin policy
        ExamDTOs.TestMeta meta = new ExamDTOs.TestMeta(
                t.getId(), t.getTestCode(), t.getName(),
                t.getDurationMinutes(), endsAtMs,

                // face verify
                t.isFaceVerificationEnabled(), nvl(t.getFaceWarnBeforeAutoSubmit()),

                // objects
                t.isObjectDetectionEnabled(), nvl(t.getObjectWarnBeforeAutoSubmit()),

                // anti-tab + fullscreen
                t.isAntiTabSwitchEnabled(), t.isFullScreenLockEnabled(), nvl(t.getAntiTabWarnBeforeAutoSubmit()),

                // audio / background voice
                t.isAudioAnomalyEnabled(), nvl(t.getAudioWarnBeforeAutoSubmit()),

                // gaze / eyes away
                t.isGazeDetectionEnabled(), nvl(t.getGazeWarnBeforeAutoSubmit()),

                // ✅ multi-face
                t.isMultiFaceEnabled(), nvl(t.getMultiFaceWarnBeforeAutoSubmit())
        );

        return new ExamDTOs.PaperResponse(attempt.getId(), meta, qdto, adto);
    }

    private int nvl(Integer i) { return i == null ? 0 : i; }

    @Transactional
    public ExamDTOs.AnswerDTO saveAnswer(Long attemptId, ExamDTOs.SaveAnswerRequest req) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);

        // Use getters (fields are private)
        var q = questions.findById(req.getQuestionId())
                .orElseThrow(() -> new EntityNotFoundException("Question not found"));

        var existing = answerRepo.findByAttempt_IdAndQuestion_Id(attempt.getId(), q.getId()).orElse(null);
        if (existing == null) {
            existing = new StudentAnswer(attempt, q, req.getChoiceIndex());
        } else {
            existing.setChoiceIndex(req.getChoiceIndex());
            existing.setAnsweredAt(LocalDateTime.now());
        }
        answerRepo.save(existing);
        return new ExamDTOs.AnswerDTO(q.getId(), existing.getChoiceIndex());
    }

    /**
     * Centralized: record proctor event, evaluate per-category limits, and auto-submit if exceeded.
     *
     * Categories/limits:
     *  - FACE_FAIL -> t.faceWarnBeforeAutoSubmit
     *  - MULTI_FACE -> t.multiFaceWarnBeforeAutoSubmit
     *  - VOICE -> t.audioWarnBeforeAutoSubmit
     *  - GAZE_AWAY -> t.gazeWarnBeforeAutoSubmit
     *  - OBJECT_* -> t.objectWarnBeforeAutoSubmit
     *  - TAB_SWITCH, FULLSCREEN_EXIT -> t.antiTabWarnBeforeAutoSubmit
     */
    private ExamDTOs.ProctorResult addWarningAndMaybeAutoSubmit(
            StudentTestAttempt attempt,
            StudentProctorEvent.Type type,
            String msg,
            String evidenceUrl
    ) {
        proctorRepo.save(new StudentProctorEvent(attempt, type, msg, evidenceUrl));

        // pull all events once
        var events = proctorRepo.findByAttempt_IdOrderByCreatedAtAsc(attempt.getId());

        // category counts
        long faceMismatchCount = events.stream().filter(e -> e.getType() == StudentProctorEvent.Type.FACE_FAIL).count();
        long multiFaceCount    = events.stream().filter(e -> e.getType() == StudentProctorEvent.Type.MULTI_FACE).count();
        long voiceCount        = events.stream().filter(e -> e.getType() == StudentProctorEvent.Type.VOICE).count();
        long gazeCount         = events.stream().filter(e -> e.getType() == StudentProctorEvent.Type.GAZE_AWAY).count();
        long objectCount       = events.stream().filter(e ->
                e.getType() == StudentProctorEvent.Type.OBJECT_PHONE
                        || e.getType() == StudentProctorEvent.Type.OBJECT_BOOK
                        || e.getType() == StudentProctorEvent.Type.OBJECT_SUSPECT
        ).count();
        long tabFsCount        = events.stream().filter(e ->
                e.getType() == StudentProctorEvent.Type.TAB_SWITCH
                        || e.getType() == StudentProctorEvent.Type.FULLSCREEN_EXIT
        ).count();

        Test t = attempt.getTest();

        boolean kick =
                (t.isFaceVerificationEnabled() && t.getFaceWarnBeforeAutoSubmit() != null
                        && faceMismatchCount >= t.getFaceWarnBeforeAutoSubmit())
                        ||
                        (t.isMultiFaceEnabled() && t.getMultiFaceWarnBeforeAutoSubmit() != null
                                && multiFaceCount >= t.getMultiFaceWarnBeforeAutoSubmit())
                        ||
                        (t.isAudioAnomalyEnabled() && t.getAudioWarnBeforeAutoSubmit() != null
                                && voiceCount >= t.getAudioWarnBeforeAutoSubmit())
                        ||
                        (t.isGazeDetectionEnabled() && t.getGazeWarnBeforeAutoSubmit() != null
                                && gazeCount >= t.getGazeWarnBeforeAutoSubmit())
                        ||
                        (t.isObjectDetectionEnabled() && t.getObjectWarnBeforeAutoSubmit() != null
                                && objectCount >= t.getObjectWarnBeforeAutoSubmit())
                        ||
                        (t.isAntiTabSwitchEnabled() && t.getAntiTabWarnBeforeAutoSubmit() != null
                                && tabFsCount >= t.getAntiTabWarnBeforeAutoSubmit());

        if (kick) {
            attempt.setStatus(StudentTestAttempt.Status.AUTO_SUBMITTED);
            attempt.setEndedAt(LocalDateTime.now());
            attempts.save(attempt);
            return new ExamDTOs.ProctorResult(true, true, true, "Auto-submitted due to proctoring violations");
        }
        return new ExamDTOs.ProctorResult(true, true, false, "Warning recorded");
    }

    @Transactional
    public ExamDTOs.ProctorResult proctorFaceDuringExam(Long attemptId, MultipartFile selfie) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);
        Test t = attempt.getTest();

        if (!t.isFaceVerificationEnabled()) {
            return new ExamDTOs.ProctorResult(true, false, false, "Face proctoring disabled");
        }

        var sp = requireProfile(user);
        String refUrl = Urls.ensureAbsolute(sp.getProfilePicUrl(), appProps.getPublicBaseUrl());
        var result = faceVerifier.verify(user, selfie, refUrl);

        if (Boolean.TRUE.equals(result.verified())) {
            return new ExamDTOs.ProctorResult(true, false, false, "Face verified");
        }
        return addWarningAndMaybeAutoSubmit(
                attempt, StudentProctorEvent.Type.FACE_FAIL,
                (result.message() == null ? "Face mismatch" : result.message()),
                null
        );
    }

    @Transactional
    public ExamDTOs.ProctorResult proctorObjectDuringExam(Long attemptId, MultipartFile frame) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);
        Test t = attempt.getTest();
        if (!t.isObjectDetectionEnabled()) {
            return new ExamDTOs.ProctorResult(true, false, false, "Object detection disabled");
        }

        var detections = objectDetector.detect(frame);
        if (detections == null || detections.isEmpty()) {
            return new ExamDTOs.ProctorResult(true, false, false, "Clear");
        }

        boolean phone = detections.stream().anyMatch(d -> d.name().toLowerCase().contains("phone") || d.name().toLowerCase().contains("cell"));
        boolean book  = detections.stream().anyMatch(d -> d.name().toLowerCase().contains("book"));
        String labels = detections.stream().map(ObjectDetector.Detection::name).distinct().collect(Collectors.joining(","));

        StudentProctorEvent.Type type = StudentProctorEvent.Type.OBJECT_SUSPECT;
        if (phone) type = StudentProctorEvent.Type.OBJECT_PHONE;
        else if (book) type = StudentProctorEvent.Type.OBJECT_BOOK;

        return addWarningAndMaybeAutoSubmit(
                attempt, type,
                "Suspicious objects: " + labels,
                null
        );
    }

    /**
     * Generic client events (TAB_SWITCH, FULLSCREEN_EXIT, VOICE, GAZE_AWAY, MULTI_FACE, etc.)
     */
    @Transactional
    public ExamDTOs.ProctorResult reportClientEvent(Long attemptId, String type, String message) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);

        StudentProctorEvent.Type t;
        try { t = StudentProctorEvent.Type.valueOf(type); }
        catch (Exception e) { t = StudentProctorEvent.Type.TAB_SWITCH; }

        return addWarningAndMaybeAutoSubmit(attempt, t, message, null);
    }

    @Transactional
    public ExamDTOs.SubmitResponse submitAttempt(Long attemptId) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);
        attempt.setStatus(StudentTestAttempt.Status.SUBMITTED);
        attempt.setEndedAt(LocalDateTime.now());
        attempts.save(attempt);
        return new ExamDTOs.SubmitResponse(attempt.getId(), attempt.getStatus().name());
    }

    @Transactional
    public ExamDTOs.ProctorResult proctorMultiFaceDuringExam(Long attemptId, MultipartFile frame) {
        AppUser user = requireStudent();
        var attempt = requireAttempt(attemptId, user);
        Test t = attempt.getTest();

        if (!t.isMultiFaceEnabled()) {
            return new ExamDTOs.ProctorResult(true, false, false, "Multi-face disabled");
        }

        try {
            ByteArrayResource resource = new ByteArrayResource(frame.getBytes()) {
                @Override public String getFilename() { return "frame.jpg"; }
            };

            HttpHeaders partHeaders = new HttpHeaders();
            partHeaders.setContentType(MediaType.IMAGE_JPEG);
            HttpEntity<ByteArrayResource> framePart = new HttpEntity<>(resource, partHeaders);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("frame", framePart);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);

            ResponseEntity<Map> resp = mlRestTemplate.postForEntity(
                    mlBaseUrl + "/detect/faces",
                    req,
                    Map.class
            );

            int count = 0;
            if (resp.getBody() != null) {
                Object v = resp.getBody().get("count");
                if (v instanceof Number n) {
                    count = n.intValue();
                } else if (v != null) {
                    try { count = Integer.parseInt(String.valueOf(v)); } catch (Exception ignore) {}
                }
            }

            if (count <= 1) {
                return new ExamDTOs.ProctorResult(true, false, false, "Single face");
            }

            return addWarningAndMaybeAutoSubmit(
                    attempt,
                    StudentProctorEvent.Type.MULTI_FACE,
                    "Multiple faces detected (" + count + ")",
                    null
            );

        } catch (Exception e) {
            return new ExamDTOs.ProctorResult(true, false, false, "Multi-face check error");
        }
    }

    @Transactional
    public void persistFaceVerifiedFlag(Long testId) {
        AppUser current = SecurityUtils.currentUser(users);
        var test = tests.findById(testId)
                .orElseThrow(() -> new IllegalArgumentException("Test not found"));

        var existing = faceVerifications.findByUser_IdAndTest_Id(current.getId(), test.getId())
                .orElse(new StudentFaceVerification());
        existing.setUser(current);
        existing.setTest(test);
        existing.setVerified(true);
        faceVerifications.save(existing);
    }
}
