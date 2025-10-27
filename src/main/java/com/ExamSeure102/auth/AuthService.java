package com.ExamSeure102.auth;

import com.ExamSeure102.auth.dto.AuthDTOs;
import com.ExamSeure102.org.College;
import com.ExamSeure102.org.CollegeRepository;
import com.ExamSeure102.org.DepartmentRepository;
import com.ExamSeure102.security.JwtService;
import com.ExamSeure102.student.StudentProfile;
import com.ExamSeure102.student.StudentProfileRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwt;
    private final CollegeRepository colleges;
    private final DepartmentRepository departments;
    private final StudentProfileRepository studentProfiles;

    public AuthService(AppUserRepository users,
                       RoleRepository roles,
                       PasswordEncoder encoder,
                       AuthenticationManager authManager,
                       JwtService jwt,
                       CollegeRepository colleges,
                       DepartmentRepository departments,
                       StudentProfileRepository studentProfiles) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwt = jwt;
        this.colleges = colleges;
        this.departments = departments;
        this.studentProfiles = studentProfiles;
    }

    @Transactional
    public AppUser registerStep1(AuthDTOs.@Valid Step1Register req) {
        if (!req.password().equals(req.confirmPassword()))
            throw new IllegalArgumentException("Passwords do not match");
        if (users.existsByEmail(req.email()))
            throw new IllegalArgumentException("Email already used");
        if (users.existsByUsername(req.username()))
            throw new IllegalArgumentException("Username already used");

        var role = roles.findByName(req.role().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid role"));

        AppUser user = new AppUser();
        user.setEmail(req.email());
        user.setUsername(req.username());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setRegistrationComplete(false);
        user.getRoles().add(role);

        return users.save(user);
    }

    @Transactional
    public void adminStep2(AuthDTOs.@Valid AdminStep2 req) {
        var current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "ADMIN"))
            throw new SecurityException("Only admin");

        if (colleges.findByCustomId(req.customId()).isPresent())
            throw new IllegalArgumentException("Custom ID in use");

        College college = new College();
        college.setName(req.collegeName());
        college.setCustomId(req.customId());
        college.setAdmin(current);
        colleges.save(college);

        current.setRegistrationComplete(true);
        users.save(current);
    }

    @Transactional
    public void studentStep2(AuthDTOs.@Valid StudentStep2 req) {
        var current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "STUDENT"))
            throw new SecurityException("Only student");

        var college = colleges.findById(req.collegeId())
                .orElseThrow(() -> new EntityNotFoundException("College not found"));
        var dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department not found"));
        if (!dept.getCollege().getId().equals(college.getId()))
            throw new IllegalArgumentException("Department not in selected college");

        if (studentProfiles.existsByCollegeIdAndEnrollmentNo(college.getId(), req.enrollmentNo()))
            throw new IllegalArgumentException("Enrollment already exists");

        StudentProfile sp = new StudentProfile();
        sp.setUser(current);
        sp.setCollege(college);
        sp.setDepartment(dept);
        sp.setEnrollmentNo(req.enrollmentNo());
        sp.setClassName(req.className());
        sp.setDivisionName(req.divisionName());
        sp.setProfilePicUrl(req.profilePicUrl());
        studentProfiles.save(sp);

        current.setRegistrationComplete(true);
        users.save(current);
    }

    /** Authenticate and mint a JWT using the new JwtService API. */
    public String login(String username, String password) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        var user = users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        // Build role names from your Role entity: ["ROLE_STUDENT", ...]
        List<String> roleNames = user.getRoles().stream()
                .map(r -> {
                    String n = r.getName();
                    return n != null && n.startsWith("ROLE_") ? n : "ROLE_" + n;
                })
                .toList();

        return jwt.generate(user.getUsername(), roleNames);
    }

    // AuthService.java
    public AppUser loginAndReturnUser(String username, String password) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        return users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
    }

}
