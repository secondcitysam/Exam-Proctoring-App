package com.ExamSeure102.exam.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class QuestionDTOs {

    public record QuestionResponse(
            Long id,
            Long testId,
            String text,          // maps to entity.body
            Integer marks,
            Integer orderIndex,   // maps to entity.idx
            Integer correctIndex,
            List<String> options
    ) {}

    public record CreateQuestionRequest(
            @NotBlank String text,
            @NotNull @Min(1) Integer marks,
            @NotNull @Size(min = 2, max = 6) List<@NotBlank String> options,
            @NotNull @Min(0) Integer correctIndex,
            Integer orderIndex // optional; if null = append
    ) {}

    public record BulkCreateRequest(
            @NotNull @Size(min = 1) List<CreateQuestionRequest> questions
    ) {}

    public record UpdateQuestionRequest(
            @NotBlank String text,
            @NotNull @Min(1) Integer marks,
            @NotNull @Size(min = 2, max = 6) List<@NotBlank String> options,
            @NotNull @Min(0) Integer correctIndex
    ) {}

    public record ReorderRequest(
            @NotNull @Size(min = 1) List<@NotNull Long> questionIdsInOrder
    ) {}

    public record ProctoringSettingsResponse(
            boolean faceVerificationEnabled,
            Integer faceWarnBeforeAutoSubmit,
            boolean multiFaceEnabled,
            Integer multiFaceWarnBeforeAutoSubmit,
            boolean audioAnomalyEnabled,
            Integer audioWarnBeforeAutoSubmit,
            boolean objectDetectionEnabled,
            Integer objectWarnBeforeAutoSubmit,
            boolean antiTabSwitchEnabled,
            boolean fullScreenLockEnabled,
            Integer antiTabWarnBeforeAutoSubmit
    ) {}

    public record UpdateProctoringSettingsRequest(
            boolean faceVerificationEnabled,
            @NotNull @Min(0) Integer faceWarnBeforeAutoSubmit,
            boolean multiFaceEnabled,
            @NotNull @Min(0) Integer multiFaceWarnBeforeAutoSubmit,
            boolean audioAnomalyEnabled,
            @NotNull @Min(0) Integer audioWarnBeforeAutoSubmit,
            boolean objectDetectionEnabled,
            @NotNull @Min(0) Integer objectWarnBeforeAutoSubmit,
            boolean antiTabSwitchEnabled,
            boolean fullScreenLockEnabled,
            @NotNull @Min(0) Integer antiTabWarnBeforeAutoSubmit
    ) {}
}
