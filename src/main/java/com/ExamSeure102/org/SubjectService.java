package com.ExamSeure102.org;

import com.ExamSeure102.auth.AppUser;
import com.ExamSeure102.auth.AppUserRepository;
import com.ExamSeure102.auth.SecurityUtils;
import com.ExamSeure102.org.dto.SubjectDTOs.CreateSubjectRequest;
import com.ExamSeure102.org.dto.SubjectDTOs.SubjectResponse;
import com.ExamSeure102.org.dto.SubjectDTOs.UpdateSubjectRequest;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository subjects;
    private final DepartmentRepository departments;
    private final CollegeRepository colleges;
    private final AppUserRepository users;

    // ✅ Manual constructor instead of Lombok @RequiredArgsConstructor
    public SubjectService(SubjectRepository subjects,
                          DepartmentRepository departments,
                          CollegeRepository colleges,
                          AppUserRepository users) {
        this.subjects = subjects;
        this.departments = departments;
        this.colleges = colleges;
        this.users = users;
    }

    private Long requireAdminCollegeId() {
        AppUser current = SecurityUtils.currentUser(users);
        if (!SecurityUtils.hasRole(current, "ADMIN")) {
            throw new SecurityException("Only admins can manage subjects");
        }
        var college = colleges.findByAdmin_Id(current.getId())
                .orElseThrow(() -> new IllegalStateException("Admin has not registered a college yet (complete step-2)"));
        return college.getId();
    }

    /** List subjects. If departmentId provided, filter by it; else all subjects in admin college. */
    public List<SubjectResponse> list(Long departmentId) {
        Long collegeId = requireAdminCollegeId();

        List<Subject> list;
        if (departmentId != null) {
            // ensure department belongs to this admin's college
            var dept = departments.findById(departmentId)
                    .orElseThrow(() -> new EntityNotFoundException("Department not found"));
            if (!dept.getCollege().getId().equals(collegeId)) {
                throw new SecurityException("Department does not belong to your college");
            }
            list = subjects.findByDepartmentId(departmentId);
        } else {
            list = subjects.findByDepartment_College_Id(collegeId);
        }

        return list.stream()
                .map(s -> new SubjectResponse(s.getId(), s.getDepartment().getId(), s.getCourseCode(), s.getName()))
                .toList();
    }

    @Transactional
    public SubjectResponse create(CreateSubjectRequest req) {
        Long collegeId = requireAdminCollegeId();

        Department dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department not found"));

        if (!dept.getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot add subject to a department outside your college");
        }

        if (subjects.existsByDepartmentIdAndCourseCode(dept.getId(), req.courseCode()))
            throw new IllegalArgumentException("Course code already exists in this department");
        if (subjects.existsByDepartmentIdAndName(dept.getId(), req.name()))
            throw new IllegalArgumentException("Subject name already exists in this department");

        Subject s = new Subject();
        s.setDepartment(dept);
        s.setCourseCode(req.courseCode().trim());
        s.setName(req.name().trim());
        s = subjects.save(s);

        return new SubjectResponse(s.getId(), dept.getId(), s.getCourseCode(), s.getName());
    }

    @Transactional
    public SubjectResponse update(Long id, UpdateSubjectRequest req) {
        Long collegeId = requireAdminCollegeId();

        Subject s = subjects.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Subject not found"));

        if (!s.getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot modify a subject outside your college");
        }

        // uniqueness checks allowing same value on self
        Long deptId = s.getDepartment().getId();
        if (!s.getCourseCode().equals(req.courseCode())
                && subjects.existsByDepartmentIdAndCourseCode(deptId, req.courseCode())) {
            throw new IllegalArgumentException("Course code already exists in this department");
        }
        if (!s.getName().equals(req.name())
                && subjects.existsByDepartmentIdAndName(deptId, req.name())) {
            throw new IllegalArgumentException("Subject name already exists in this department");
        }

        s.setCourseCode(req.courseCode().trim());
        s.setName(req.name().trim());
        s = subjects.save(s);

        return new SubjectResponse(s.getId(), deptId, s.getCourseCode(), s.getName());
    }

    @Transactional
    public void delete(Long id) {
        Long collegeId = requireAdminCollegeId();

        Subject s = subjects.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Subject not found"));

        if (!s.getDepartment().getCollege().getId().equals(collegeId)) {
            throw new SecurityException("Cannot delete a subject outside your college");
        }

        subjects.delete(s);
    }
}
