package com.hms.doctor.service;

import com.hms.doctor.dto.DepartmentRequest;
import com.hms.doctor.exception.ApiException;
import com.hms.doctor.model.Department;
import com.hms.doctor.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public Department createDepartment(DepartmentRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (isBlank(req.getCode())) errors.put("code", "Department code is required");
        if (isBlank(req.getName())) errors.put("name", "Department name is required");
        if (!errors.isEmpty()) throw new ApiException(400, "Validation failed", errors);

        String code = req.getCode().trim().toUpperCase();
        String name = req.getName().trim();
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(409, "Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(409, "Department name already exists: " + name);
        }

        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setDescription(req.getDescription());
        d.setFloorLocation(req.getFloorLocation());
        d.setHeadDoctorId(req.getHeadDoctorId());
        d.setActive(req.getActive() == null || req.getActive());
        return departmentRepository.save(d);
    }

    public List<Department> getAllDepartments(boolean activeOnly) {
        return activeOnly ? departmentRepository.findByActiveTrueOrderByNameAsc() : departmentRepository.findAll();
    }

    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Department not found with id: " + id));
    }

    @Transactional
    public Department updateDepartment(Long id, DepartmentRequest req) {
        Department d = getDepartmentById(id);
        if (!isBlank(req.getName())) d.setName(req.getName().trim());
        if (!isBlank(req.getCode())) d.setCode(req.getCode().trim().toUpperCase());
        if (req.getDescription() != null) d.setDescription(req.getDescription());
        if (req.getFloorLocation() != null) d.setFloorLocation(req.getFloorLocation());
        if (req.getHeadDoctorId() != null) d.setHeadDoctorId(req.getHeadDoctorId());
        if (req.getActive() != null) d.setActive(req.getActive());
        return departmentRepository.save(d);
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department d = getDepartmentById(id);
        d.setActive(false);
        departmentRepository.save(d);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
