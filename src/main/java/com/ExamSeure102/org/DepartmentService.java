package com.ExamSeure102.org;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.auth.AppUserRepository;
import com.ExamSeure102.auth.SecurityUtils;
import com.ExamSeure102.org.dto.DepartmentDTOs.CreateDepartmentRequest;
import com.ExamSeure102.org.dto.DepartmentDTOs.DepartmentResponse;
import com.ExamSeure102.org.dto.DepartmentDTOs.UpdateDepartmentRequest;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departments;
    private final CollegeRepository colleges;
    private final AppUserRepository users;

    // ===== Constructor (replacing @RequiredArgsConstructor) =====
    public DepartmentService(DepartmentRepository departments,
                             CollegeRepository colleges,
                             AppUserRepository users) {
        this.departments = departments;
        this.colleges = colleges;
        this.users = users;
    }

    // ================================
    // Helper: Require current admin's college
    // ================================
    private Long requireAdminCollegeId() {
        AppUser current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "ADMIN")) {
            throw new SecurityException("Only admins can manage departments");
        }
        var college = colleges.findByAdmin_Id(current.getId())
                .orElseThrow(() -> new IllegalStateException("Admin has not registered a college yet (complete step-2)"));
        return college.getId();
    }

    // ================================
    // Public Methods
    // ================================

    public List<DepartmentResponse> list() {
        Long collegeId = requireAdminCollegeId();
        return departments.findByCollegeId(collegeId)
                .stream()
                .map(d -> new DepartmentResponse(d.getId(), d.getCode(), d.getName()))
                .toList();
    }

    @Transactional
    public DepartmentResponse create(CreateDepartmentRequest req) {
        Long collegeId = requireAdminCollegeId();

        if (departments.existsByCollegeIdAndCode(collegeId, req.code()))
            throw new IllegalArgumentException("Department code already exists");
        if (departments.existsByCollegeIdAndName(collegeId, req.name()))
            throw new IllegalArgumentException("Department name already exists");

        // Manual object creation (no Lombok builder)
        Department d = new Department();
        d.setCollege(colleges.findById(collegeId).orElseThrow());
        d.setCode(req.code().trim());
        d.setName(req.name().trim());

        d = departments.save(d);
        return new DepartmentResponse(d.getId(), d.getCode(), d.getName());
    }

    @Transactional
    public DepartmentResponse update(Long id, UpdateDepartmentRequest req) {
        Long collegeId = requireAdminCollegeId();
        Department d = departments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department not found"));

        if (!d.getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot modify department from another college");
        }

        // Uniqueness checks (allow same value for the same row)
        if (!d.getCode().equals(req.code()) && departments.existsByCollegeIdAndCode(collegeId, req.code()))
            throw new IllegalArgumentException("Department code already exists");
        if (!d.getName().equals(req.name()) && departments.existsByCollegeIdAndName(collegeId, req.name()))
            throw new IllegalArgumentException("Department name already exists");

        d.setCode(req.code().trim());
        d.setName(req.name().trim());
        departments.save(d);

        return new DepartmentResponse(d.getId(), d.getCode(), d.getName());
    }

    @Transactional
    public void delete(Long id) {
        Long collegeId = requireAdminCollegeId();
        Department d = departments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department not found"));

        if (!d.getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot delete department from another college");
        }

        departments.delete(d);
    }
}
