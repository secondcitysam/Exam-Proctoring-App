// src/main/java/com/ExamSeure102/exam/AdminDebugController.java
package com.ExamSeure102.exam;

import com.ExamSeure102.auth.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/debug")
@RequiredArgsConstructor
public class AdminDebugController {

    private final TestService testService;
    private final QuestionRepository questionRepository;
    private final AppUserRepository users;

    record QuestionDebug(
            Long id,
            Integer idx,
            String text,
            Integer marks,
            Integer storedCorrectIndex,
            List<String> cleanedOptionTexts,
            Integer rawOptionCount
    ) {}

    @GetMapping("/tests/{testId}/questions")
    public Map<String, Object> dumpQuestions(@PathVariable Long testId) {
        // Reuse the same security you use elsewhere
        // (this throws if not allowed)
        var meta = testService.getMeta(testId);

        var qs = questionRepository.findWithOptionsByTestIdOrderByIdxAsc(testId);
        List<QuestionDebug> out = new ArrayList<>();

        for (var q : qs) {
            List<String> texts = new ArrayList<>();
            var ents = q.getOptions();
            if (ents != null) {
                for (var e : ents) {
                    String txt = null;
                    try { txt = (String)e.getClass().getMethod("getText").invoke(e); } catch (Exception ignore) {}
                    if (txt == null) try { txt = (String)e.getClass().getMethod("getValue").invoke(e); } catch (Exception ignore) {}
                    if (txt == null) txt = e.toString();
                    txt = txt == null ? null : txt.trim();
                    if (txt != null && !txt.isEmpty()) texts.add(txt);
                }
            }
            out.add(new QuestionDebug(
                    q.getId(),
                    q.getIdx(),
                    q.getBody(),
                    q.getMarks(),
                    q.getCorrectIndex(),
                    texts,
                    ents == null ? 0 : ents.size()
            ));
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("testId", testId);
        resp.put("meta", meta);
        resp.put("questions", out);
        return resp;
    }
}
