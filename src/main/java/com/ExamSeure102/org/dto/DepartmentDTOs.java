package com.ExamSeure102.org.dto;

import jakarta.validation.constraints.NotBlank;

public final class DepartmentDTOs {

    public record DepartmentResponse(
            Long id,
            String code,
            String name
    ) {}

    public record CreateDepartmentRequest(
            @NotBlank String code,
            @NotBlank String name
    ) {}

    public record UpdateDepartmentRequest(
            @NotBlank String code,
            @NotBlank String name
    ) {}
}
