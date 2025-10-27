package com.ExamSeure102.exam;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.auth.AppUserRepository;
import com.ExamSeure102.auth.SecurityUtils;
import com.ExamSeure102.exam.dto.QuestionDTOs.*;
import com.ExamSeure102.org.CollegeRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class QuestionService {

    private final QuestionRepository questions;
    private final TestRepository tests;
    private final CollegeRepository colleges;
    private final AppUserRepository users;

    // ===== Constructor (replacing @RequiredArgsConstructor) =====
    public QuestionService(QuestionRepository questions,
                           TestRepository tests,
                           CollegeRepository colleges,
                           AppUserRepository users) {
        this.questions = questions;
        this.tests = tests;
        this.colleges = colleges;
        this.users = users;
    }

    // =======================
    // Helper Methods
    // =======================
    private Long requireAdminCollegeId() {
        AppUser current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "ADMIN"))
            throw new SecurityException("Only admins can manage questions");
        var college = colleges.findByAdmin_Id(current.getId())
                .orElseThrow(() -> new IllegalStateException("Admin has not registered a college yet (complete step-2)"));
        return college.getId();
    }

    private Test requireTestInMyCollege(Long testId) {
        Long collegeId = requireAdminCollegeId();
        Test t = tests.findById(testId).orElseThrow(() -> new EntityNotFoundException("Test not found"));
        if (!t.getSubject().getDepartment().getCollege().getId().equals(collegeId))
            throw new SecurityException("Test is outside your college");
        return t;
    }

    private static QuestionResponse toDTO(Question q) {
        List<String> opts = q.getOptions().stream()
                .sorted(Comparator.comparingInt(QuestionOption::getOptIndex))
                .map(QuestionOption::getText)
                .toList();
        return new QuestionResponse(
                q.getId(),
                q.getTest().getId(),
                q.getBody(),
                q.getMarks(),
                q.getIdx(),
                q.getCorrectIndex(),
                opts
        );
    }

    // =======================
    // Service Methods
    // =======================

    public List<QuestionResponse> list(Long testId) {
        requireTestInMyCollege(testId);
        return questions.findByTestIdOrderByIdxAsc(testId)
                .stream()
                .map(QuestionService::toDTO)
                .toList();
    }

    @Transactional
    public List<QuestionResponse> bulkCreate(Long testId, BulkCreateRequest req) {
        Test test = requireTestInMyCollege(testId);
        long existing = questions.countByTestId(test.getId());
        int baseOrder = (int) existing;

        List<QuestionResponse> out = new ArrayList<>();
        for (int i = 0; i < req.questions().size(); i++) {
            var qreq = req.questions().get(i);
            int order = qreq.orderIndex() != null ? qreq.orderIndex() : baseOrder + i;
            out.add(createOne(test, qreq, order));
        }
        return out;
    }

    @Transactional
    public QuestionResponse create(Long testId, CreateQuestionRequest req) {
        Test test = requireTestInMyCollege(testId);
        int order = req.orderIndex() != null ? req.orderIndex() : (int) questions.countByTestId(test.getId());
        return createOne(test, req, order);
    }

    private QuestionResponse createOne(Test test, CreateQuestionRequest req, int order) {
        if (req.correctIndex() < 0 || req.correctIndex() >= req.options().size())
            throw new IllegalArgumentException("correctIndex out of range");

        Question q = new Question();
        q.setTest(test);
        q.setBody(req.text().trim());
        q.setMarks(req.marks());
        q.setIdx(order);
        q.setCorrectIndex(req.correctIndex());

        // options
        List<QuestionOption> opts = new ArrayList<>();
        for (int i = 0; i < req.options().size(); i++) {
            QuestionOption o = new QuestionOption(q, i, req.options().get(i).trim());
            opts.add(o);
        }
        q.setOptions(opts);

        q = questions.save(q);
        return toDTO(q);
    }

    @Transactional
    public QuestionResponse update(Long questionId, UpdateQuestionRequest req) {
        Question q = questions.findById(questionId)
                .orElseThrow(() -> new EntityNotFoundException("Question not found"));
        requireTestInMyCollege(q.getTest().getId());

        if (req.correctIndex() < 0 || req.correctIndex() >= req.options().size())
            throw new IllegalArgumentException("correctIndex out of range");

        q.setBody(req.text().trim());
        q.setMarks(req.marks());
        q.setCorrectIndex(req.correctIndex());

        // Replace options
        q.getOptions().clear();
        for (int i = 0; i < req.options().size(); i++) {
            QuestionOption o = new QuestionOption(q, i, req.options().get(i).trim());
            q.getOptions().add(o);
        }

        q = questions.save(q);
        return toDTO(q);
    }

    @Transactional
    public void delete(Long questionId) {
        Question q = questions.findById(questionId)
                .orElseThrow(() -> new EntityNotFoundException("Question not found"));
        requireTestInMyCollege(q.getTest().getId());
        questions.delete(q);
    }

    @Transactional
    public List<QuestionResponse> reorder(Long testId, ReorderRequest req) {
        Test t = requireTestInMyCollege(testId);
        List<Question> all = questions.findByTestIdOrderByIdxAsc(t.getId());

        if (req.questionIdsInOrder().size() != all.size())
            throw new IllegalArgumentException("Order size mismatch");

        Map<Long, Question> map = new HashMap<>();
        for (Question q : all) map.put(q.getId(), q);

        for (int i = 0; i < req.questionIdsInOrder().size(); i++) {
            Long id = req.questionIdsInOrder().get(i);
            Question q = map.get(id);
            if (q == null) throw new IllegalArgumentException("Unknown question id: " + id);
            q.setIdx(i);
        }
        questions.saveAll(all);

        return all.stream()
                .sorted(Comparator.comparingInt(Question::getIdx))
                .map(QuestionService::toDTO)
                .toList();
    }

    private void ensureEditable(Test t) {
        if (t.isQuestionsLocked()) throw new IllegalStateException("Question set is finalized. Unfinalize to edit.");
    }


}
