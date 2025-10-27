package com.ExamSeure102.auth;

import com.ExamSeure102.auth.dto.AuthDTOs.AdminStep2;
import com.ExamSeure102.auth.dto.AuthDTOs.JwtResponse;
import com.ExamSeure102.auth.dto.AuthDTOs.Login;
import com.ExamSeure102.auth.dto.AuthDTOs.Step1Register;
import com.ExamSeure102.auth.dto.AuthDTOs.StudentStep2;
import com.ExamSeure102.org.CollegeRepository;
import com.ExamSeure102.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AppUserRepository users;
    private final CollegeRepository colleges;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            AppUserRepository users,
            CollegeRepository colleges
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.users = users;
        this.colleges = colleges;
    }

    @PostMapping("/register/step1")
    public ResponseEntity<JwtResponse> registerStep1(@RequestBody @Valid Step1Register req) {
        var user = authService.registerStep1(req);

        // roles from Role entity
        List<String> roles = user.getRoles().stream()
                .map(r -> {
                    String n = r.getName();
                    return n != null && n.startsWith("ROLE_") ? n : "ROLE_" + n;
                })
                .toList();

        var token = jwtService.generate(user.getUsername(), roles);
        return ResponseEntity.ok(new JwtResponse(token));
    }

    @PostMapping("/register/admin/step2")
    public ResponseEntity<Map<String, String>> adminStep2(@RequestBody @Valid AdminStep2 req) {
        authService.adminStep2(req);
        return ResponseEntity.ok(Map.of("message", "Admin step-2 complete"));
    }

    @PostMapping("/register/student/step2")
    public ResponseEntity<Map<String, String>> studentStep2(@RequestBody @Valid StudentStep2 req) {
        authService.studentStep2(req);
        return ResponseEntity.ok(Map.of("message", "Student step-2 complete"));
    }

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@RequestBody @Valid Login req) {
        String token = authService.login(req.username(), req.password());
        return ResponseEntity.ok(new JwtResponse(token));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me() {
        var current = SecurityUtils.currentUser(users);

        boolean isAdmin = current.getRoles().stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r.getName()) || "ROLE_ADMIN".equalsIgnoreCase(r.getName()));
        boolean hasCollege = isAdmin && colleges.findByAdmin_Id(current.getId()).isPresent();

        // expose roles as ["ROLE_..."]
        List<String> roles = current.getRoles().stream()
                .map(r -> {
                    String n = r.getName();
                    return n != null && n.startsWith("ROLE_") ? n : "ROLE_" + n;
                })
                .toList();

        return ResponseEntity.ok(Map.of(
                "username", current.getUsername(),
                "email", current.getEmail(),
                "registrationComplete", current.isRegistrationComplete(),
                "roles", roles,
                "hasCollege", hasCollege
        ));
    }
}
