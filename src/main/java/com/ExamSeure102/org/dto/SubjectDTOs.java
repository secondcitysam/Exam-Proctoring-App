package com.ExamSeure102.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class SubjectDTOs {

    public record SubjectResponse(
            Long id,
            Long departmentId,
            String courseCode,
            String name
    ) {}

    public record CreateSubjectRequest(
            @NotNull Long departmentId,
            @NotBlank String courseCode,
            @NotBlank String name
    ) {}

    public record UpdateSubjectRequest(
            @NotBlank String courseCode,
            @NotBlank String name
    ) {}
}
