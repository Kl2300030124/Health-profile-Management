package com.hms.doctor.repository;

import com.hms.doctor.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByEmailIgnoreCase(String email);
    Optional<Doctor> findByUserId(Long userId);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);
    List<Doctor> findByDepartmentId(Long departmentId);
    List<Doctor> findByStatus(String status);

    @Query("SELECT d FROM Doctor d WHERE " +
           "(:deptId IS NULL OR d.department.id = :deptId) AND " +
           "(:spec IS NULL OR LOWER(d.specialization) LIKE LOWER(CONCAT('%', :spec, '%'))) AND " +
           "(:name IS NULL OR LOWER(d.firstName) LIKE LOWER(CONCAT('%', :name, '%')) " +
           " OR LOWER(d.lastName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:status IS NULL OR d.status = :status)")
    List<Doctor> search(@Param("deptId") Long departmentId,
                        @Param("spec") String specialization,
                        @Param("name") String name,
                        @Param("status") String status);
}
