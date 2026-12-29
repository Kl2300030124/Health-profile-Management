-- =============================================================================
-- Hospital Management System (HMS) - MySQL Initialization Script
-- Creates one dedicated database per microservice (Database-per-Service pattern)
-- JPA/Hibernate automatically creates/updates all tables on service startup
-- (spring.jpa.hibernate.ddl-auto=update). Complete DDL is also provided below
-- so schemas can be inspected or provisioned manually before startup.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS hms_auth_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_patient_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_doctor_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_appointment_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_medical_record_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_billing_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS hms_notification_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 1. AuthService (hms_auth_db)
-- -----------------------------------------------------------------------------
USE hms_auth_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    role VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 2. PatientService (hms_patient_db)
-- -----------------------------------------------------------------------------
USE hms_patient_db;

CREATE TABLE IF NOT EXISTS patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    patient_code VARCHAR(40) NOT NULL UNIQUE,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(30),
    date_of_birth DATE,
    gender VARCHAR(20),
    blood_group VARCHAR(10),
    address VARCHAR(500),
    emergency_contact_name VARCHAR(120),
    emergency_contact_phone VARCHAR(30),
    allergies VARCHAR(500),
    medical_notes VARCHAR(1000),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_patients_user_id (user_id),
    INDEX idx_patients_email (email),
    INDEX idx_patients_name (first_name, last_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS patient_history_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    reference_id BIGINT,
    title VARCHAR(180) NOT NULL,
    summary VARCHAR(1000),
    recorded_by_role VARCHAR(30),
    event_timestamp DATETIME(6) NOT NULL,
    CONSTRAINT fk_history_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    INDEX idx_history_patient_time (patient_id, event_timestamp)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 3. DoctorService (hms_doctor_db)
-- -----------------------------------------------------------------------------
USE hms_doctor_db;

CREATE TABLE IF NOT EXISTS departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    floor_location VARCHAR(80),
    head_doctor_id BIGINT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    department_id BIGINT NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(30),
    specialization VARCHAR(120) NOT NULL,
    qualification VARCHAR(160),
    experience_years INT NOT NULL DEFAULT 0,
    consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 500.00,
    license_number VARCHAR(80) NOT NULL UNIQUE,
    bio VARCHAR(1000),
    status VARCHAR(25) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_doctor_department FOREIGN KEY (department_id) REFERENCES departments(id),
    INDEX idx_doctors_dept (department_id),
    INDEX idx_doctors_specialization (specialization),
    INDEX idx_doctors_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctor_availability (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    available_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_duration_minutes INT NOT NULL DEFAULT 30,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    appointment_id BIGINT,
    notes VARCHAR(255),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE,
    UNIQUE KEY uq_doctor_date_start (doctor_id, available_date, start_time),
    INDEX idx_avail_date_status (available_date, status)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 4. AppointmentService (hms_appointment_db)
-- -----------------------------------------------------------------------------
USE hms_appointment_db;

CREATE TABLE IF NOT EXISTS appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_number VARCHAR(40) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    patient_name VARCHAR(160),
    patient_email VARCHAR(160),
    doctor_id BIGINT NOT NULL,
    doctor_name VARCHAR(160),
    department_id BIGINT,
    department_name VARCHAR(120),
    availability_slot_id BIGINT,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    consultation_fee DECIMAL(10, 2) NOT NULL DEFAULT 500.00,
    reason_for_visit VARCHAR(500),
    symptoms VARCHAR(500),
    consultation_notes VARCHAR(1500),
    cancellation_reason VARCHAR(500),
    status VARCHAR(25) NOT NULL DEFAULT 'BOOKED',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_appt_patient (patient_id),
    INDEX idx_appt_doctor_date (doctor_id, appointment_date),
    INDEX idx_appt_status (status)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 5. MedicalRecordService (hms_medical_record_db)
-- -----------------------------------------------------------------------------
USE hms_medical_record_db;

CREATE TABLE IF NOT EXISTS medical_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_number VARCHAR(40) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_id BIGINT,
    visit_date DATE NOT NULL,
    chief_complaint VARCHAR(500) NOT NULL,
    symptoms VARCHAR(1000),
    diagnosis VARCHAR(1000) NOT NULL,
    vital_signs VARCHAR(500),
    treatment_plan VARCHAR(1500),
    lab_notes VARCHAR(1000),
    follow_up_date DATE,
    follow_up_instructions VARCHAR(1000),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_emr_patient (patient_id),
    INDEX idx_emr_doctor (doctor_id),
    INDEX idx_emr_appointment (appointment_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS prescriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prescription_number VARCHAR(40) NOT NULL UNIQUE,
    medical_record_id BIGINT,
    appointment_id BIGINT,
    patient_id BIGINT NOT NULL,
    patient_email VARCHAR(160),
    doctor_id BIGINT NOT NULL,
    doctor_name VARCHAR(160),
    issued_date DATE NOT NULL,
    valid_until DATE,
    diagnosis_summary VARCHAR(500),
    general_instructions VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_rx_record FOREIGN KEY (medical_record_id) REFERENCES medical_records(id) ON DELETE SET NULL,
    INDEX idx_rx_patient (patient_id),
    INDEX idx_rx_doctor (doctor_id),
    INDEX idx_rx_appointment (appointment_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS prescription_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prescription_id BIGINT NOT NULL,
    medication_name VARCHAR(160) NOT NULL,
    dosage VARCHAR(80) NOT NULL,
    frequency VARCHAR(80) NOT NULL,
    duration_days INT NOT NULL,
    route VARCHAR(40) NOT NULL DEFAULT 'ORAL',
    quantity INT NOT NULL DEFAULT 1,
    instructions VARCHAR(500),
    CONSTRAINT fk_rx_item_prescription FOREIGN KEY (prescription_id) REFERENCES prescriptions(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 6. BillingService (hms_billing_db)
-- -----------------------------------------------------------------------------
USE hms_billing_db;

CREATE TABLE IF NOT EXISTS bills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(40) NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    patient_email VARCHAR(160),
    appointment_id BIGINT,
    doctor_id BIGINT,
    subtotal DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    paid_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    balance_due DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
    issued_at DATETIME(6) NOT NULL,
    due_date DATE,
    notes VARCHAR(1000),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_bill_patient (patient_id),
    INDEX idx_bill_appointment (appointment_id),
    INDEX idx_bill_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bill_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_id BIGINT NOT NULL,
    description VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL DEFAULT 'CONSULTATION',
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(12, 2) NOT NULL,
    line_total DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_bill_item_bill FOREIGN KEY (bill_id) REFERENCES bills(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_reference VARCHAR(50) NOT NULL UNIQUE,
    bill_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    transaction_id VARCHAR(120),
    status VARCHAR(25) NOT NULL DEFAULT 'COMPLETED',
    notes VARCHAR(500),
    paid_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_payment_bill FOREIGN KEY (bill_id) REFERENCES bills(id) ON DELETE CASCADE,
    INDEX idx_payment_bill (bill_id),
    INDEX idx_payment_patient (patient_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 7. NotificationService (hms_notification_db)
-- -----------------------------------------------------------------------------
USE hms_notification_db;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT,
    recipient_patient_id BIGINT,
    recipient_email VARCHAR(160),
    recipient_phone VARCHAR(30),
    recipient_role VARCHAR(25),
    channel VARCHAR(20) NOT NULL DEFAULT 'IN_APP',
    notification_type VARCHAR(40) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    reference_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'SENT',
    sent_at DATETIME(6) NOT NULL,
    read_at DATETIME(6),
    INDEX idx_notif_user (recipient_user_id),
    INDEX idx_notif_patient (recipient_patient_id),
    INDEX idx_notif_email (recipient_email),
    INDEX idx_notif_status (status)
) ENGINE=InnoDB;
