package com.ExamSeure102.exam.dto;

import jakarta.validation.constraints.*;

public final class TestDTOs {

    public record TestResponse(
            Long id,
            Long subjectId,
            String testCode,
            String name,
            String startTime,     // ISO-8601 string
            Integer durationMinutes,
            Integer passingMarks
    ) {}

    public record CreateTestRequest(
            @NotNull Long subjectId,
            @NotBlank String testCode,
            @NotBlank String name,
            @NotBlank String startTime,      // e.g., "2025-10-04T10:30:00"
            @NotNull @Min(1) Integer durationMinutes,
            @NotNull @Min(0) Integer passingMarks
    ) {}

    public record UpdateTestRequest(
            @NotBlank String name,
            @NotBlank String startTime,
            @NotNull @Min(1) Integer durationMinutes,
            @NotNull @Min(0) Integer passingMarks
    ) {}
}
