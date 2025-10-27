package com.ExamSeure102.auth.dto;


import jakarta.validation.constraints.*;

public final class AuthDTOs {

    // Step-1 (common for Admin & Student) — choose role: "ADMIN" or "STUDENT"
    public record Step1Register(
            @Email @NotBlank String email,
            @NotBlank String username,
            @Size(min = 8) String password,
            @Size(min = 8) String confirmPassword,
            @Pattern(regexp = "ADMIN|STUDENT", message = "role must be ADMIN or STUDENT")
            @NotBlank String role
    ) {}

    // Admin Step-2
    public record AdminStep2(
            @NotBlank String collegeName,
            @NotBlank String customId
    ) {}

    // Student Step-2
    public record StudentStep2(
            @NotNull Long collegeId,
            @NotNull Long departmentId,
            @NotBlank String enrollmentNo,
            String className,
            String divisionName,
            String profilePicUrl
    ) {}

    // Login
    public record Login(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    // JWT response
    public record JwtResponse(String token) {}
}