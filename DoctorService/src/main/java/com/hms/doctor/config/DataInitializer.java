package com.hms.doctor.config;

import com.hms.doctor.model.Department;
import com.hms.doctor.model.Doctor;
import com.hms.doctor.model.DoctorAvailability;
import com.hms.doctor.repository.DepartmentRepository;
import com.hms.doctor.repository.DoctorAvailabilityRepository;
import com.hms.doctor.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedDepartmentsAndDoctors(DepartmentRepository deptRepo,
                                                DoctorRepository doctorRepo,
                                                DoctorAvailabilityRepository availRepo,
                                                @Value("${app.seed.enabled:true}") boolean seedEnabled) {
        return args -> {
            if (!seedEnabled || deptRepo.count() > 0) return;

            Department cardio = createDept(deptRepo, "CARD", "Cardiology", "Heart and vascular care", "2nd Floor - Wing A");
            Department neuro = createDept(deptRepo, "NEUR", "Neurology", "Brain, spine, and nervous system", "3rd Floor - Wing B");
            Department ortho = createDept(deptRepo, "ORTH", "Orthopedics", "Bones, joints, and sports medicine", "1st Floor - Wing C");
            Department peds = createDept(deptRepo, "PEDI", "Pediatrics", "Infant, child, and adolescent care", "2nd Floor - Wing B");
            Department gen = createDept(deptRepo, "GENM", "General Medicine", "Primary care and internal medicine", "Ground Floor - Wing A");

            Doctor d1 = createDoctor(doctorRepo, cardio, "Ananya", "Rao", "ananya.rao@hms.local", "+91-9000000011",
                    "Cardiologist", "MD, DM Cardiology", 12, "800.00", "MED-CARD-1001", "Senior interventional cardiologist.");
            Doctor d2 = createDoctor(doctorRepo, neuro, "Vikram", "Mehta", "vikram.mehta@hms.local", "+91-9000000012",
                    "Neurologist", "MD, DM Neurology", 10, "900.00", "MED-NEUR-1002", "Specialist in headache and stroke care.");
            Doctor d3 = createDoctor(doctorRepo, ortho, "Arjun", "Kapoor", "arjun.kapoor@hms.local", "+91-9000000013",
                    "Orthopedic Surgeon", "MS Orthopedics", 9, "700.00", "MED-ORTH-1003", "Joint replacement and sports injuries.");
            Doctor d4 = createDoctor(doctorRepo, peds, "Priya", "Nair", "priya.nair@hms.local", "+91-9000000014",
                    "Pediatrician", "MD Pediatrics", 8, "600.00", "MED-PEDI-1004", "Childhood immunization and wellness.");
            Doctor d5 = createDoctor(doctorRepo, gen, "Meera", "Iyer", "meera.iyer@hms.local", "+91-9000000015",
                    "General Physician", "MBBS, MD Internal Medicine", 11, "500.00", "MED-GENM-1005", "Preventive and chronic disease care.");

            LocalDate tomorrow = LocalDate.now().plusDays(1);
            for (Doctor d : new Doctor[]{d1, d2, d3, d4, d5}) {
                seedSlot(availRepo, d, tomorrow, LocalTime.of(9, 0), LocalTime.of(9, 30));
                seedSlot(availRepo, d, tomorrow, LocalTime.of(9, 30), LocalTime.of(10, 0));
                seedSlot(availRepo, d, tomorrow, LocalTime.of(10, 0), LocalTime.of(10, 30));
                seedSlot(availRepo, d, tomorrow, LocalTime.of(14, 0), LocalTime.of(14, 30));
            }
        };
    }

    private Department createDept(DepartmentRepository repo, String code, String name, String desc, String floor) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setDescription(desc);
        d.setFloorLocation(floor);
        d.setActive(true);
        return repo.save(d);
    }

    private Doctor createDoctor(DoctorRepository repo, Department dept, String fn, String ln, String email,
                                String phone, String spec, String qual, int exp, String fee, String license, String bio) {
        Doctor doc = new Doctor();
        doc.setDepartment(dept);
        doc.setFirstName(fn);
        doc.setLastName(ln);
        doc.setEmail(email);
        doc.setPhone(phone);
        doc.setSpecialization(spec);
        doc.setQualification(qual);
        doc.setExperienceYears(exp);
        doc.setConsultationFee(new BigDecimal(fee));
        doc.setLicenseNumber(license);
        doc.setBio(bio);
        doc.setStatus("AVAILABLE");
        return repo.save(doc);
    }

    private void seedSlot(DoctorAvailabilityRepository repo, Doctor doctor, LocalDate date, LocalTime start, LocalTime end) {
        DoctorAvailability slot = new DoctorAvailability();
        slot.setDoctor(doctor);
        slot.setAvailableDate(date);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setSlotDurationMinutes(30);
        slot.setStatus("OPEN");
        repo.save(slot);
    }
}
