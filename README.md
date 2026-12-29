# Hospital Management System (HMS)

Spring Boot 3.5.0 + Java 21 + MySQL 8.0 microservices backend implementing all required modules, microservices, and the end-to-end case study scenario.

## Architecture & Microservices

| Microservice | Port | MySQL Database | Responsibilities |
|---|---:|---|---|
| **AuthService** | `8081` | `hms_auth_db` | User registration, login, BCrypt hashing, JWT issue/validation, role-based access (`PATIENT`, `DOCTOR`, `ADMIN`). Auto-creates patient profile in `PatientService` and sends welcome notification. |
| **PatientService** | `8082` | `hms_patient_db` | Patient profile CRUD & search, timeline events, and aggregated **Patient History** (`GET /api/patients/{id}/history`). |
| **DoctorService** | `8083` | `hms_doctor_db` | **Department Management**, **Doctor Profile Management**, **Doctor Availability Scheduling**, available-doctor search, and slot book/release. |
| **AppointmentService** | `8084` | `hms_appointment_db` | **Appointment Booking**, rescheduling, cancellation, consultation lifecycle, slot reservation, auto-billing on completion, notifications, and history logging. |
| **MedicalRecordService** | `8085` | `hms_medical_record_db` | **Electronic Medical Records (EMR)** and **Prescription Management** (with itemized medications), notifications, and history logging. |
| **BillingService** | `8086` | `hms_billing_db` | **Billing and Payment Management** (itemized invoices, tax/discount, partial/full payments, refunds, revenue summary), notifications, and history logging. |
| **NotificationService** | `8087` | `hms_notification_db` | Persistent notification dispatch log (`EMAIL`, `SMS`, `IN_APP`), unread count, mark-as-read / mark-all-read. |

## Functional Module Mapping

1. **Patient Registration and Login** → `AuthService` (`/api/auth/register`, `/api/auth/login`, `/api/auth/validate`, `/api/auth/me`) + `PatientService` (`/api/patients`)
2. **Doctor Profile Management** → `DoctorService` (`/api/doctors`)
3. **Department Management** → `DoctorService` (`/api/departments`)
4. **Appointment Booking** → `AppointmentService` (`/api/appointments`)
5. **Doctor Availability Scheduling** → `DoctorService` (`/api/availability`, `/api/doctors/available`)
6. **Electronic Medical Records** → `MedicalRecordService` (`/api/medical-records`)
7. **Prescription Management** → `MedicalRecordService` (`/api/prescriptions`)
8. **Billing and Payment Management** → `BillingService` (`/api/bills`, `/api/bills/{id}/payments`, `/api/bills/summary`)
9. **Patient History** → `PatientService` (`/api/patients/{id}/history`, `/api/patients/{id}/history/events`)

## Default Seeded Accounts (`app.seed.enabled=true`)

| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@hms.local` | `Admin@123` |
| `DOCTOR` | `ananya.rao@hms.local` | `Doctor@123` |
| `DOCTOR` | `vikram.mehta@hms.local` | `Doctor@123` |

`DoctorService` also seeds 5 departments (Cardiology, Neurology, Orthopedics, Pediatrics, General Medicine), 5 doctors, and open availability slots for tomorrow.

## Quick Start

### 1. Prepare MySQL
Run [database/init-mysql.sql](database/init-mysql.sql) against your MySQL 8.0 server (or simply ensure MySQL is running — JDBC URLs include `createDatabaseIfNotExist=true` and Hibernate auto-creates all tables via `ddl-auto=update`).

### 2. Build All 7 Microservices
```powershell
mvn clean package
```

### 3. Run All 7 Microservices
```powershell
.\scripts\start-all.ps1 -DbHost localhost -DbPort 3306 -DbUsername root -DbPassword root
```
Or with Docker Compose:
```powershell
docker compose up -d
```

### 4. Verify the Case Study End-to-End
```powershell
.\scripts\test-case-study.ps1
```
This executes the exact scenario:
1. Patient registers → `AuthService` creates account, auto-provisions `PatientService` profile, sends welcome notification via `NotificationService`.
2. Patient searches available doctors (`GET /api/doctors/available`).
3. Patient books an appointment (`POST /api/appointments`) → reserves slot in `DoctorService`, notifies patient, records history event.
4. Doctor logs in, records an Electronic Medical Record (`POST /api/medical-records`), and issues a Prescription (`POST /api/prescriptions`).
5. Doctor completes consultation (`POST /api/appointments/{id}/complete`) → auto-generates invoice in `BillingService`.
6. Patient pays invoice (`POST /api/bills/{id}/payments`) → status updates to `PAID`, receipt notification sent.
7. Verified notifications (`GET /api/notifications/patient/{id}`) and unified patient history (`GET /api/patients/{id}/history`).

To stop all services:
```powershell
.\scripts\stop-all.ps1
```

## Security Notes
- Stateless JWT authentication shared across all 7 microservices (`JWT_SECRET` environment variable).
- Inter-service calls authenticate via `X-Service-Key` (`INTERNAL_SERVICE_KEY` environment variable).
- Configure production secrets via environment variables rather than defaults.
- Postman collection available at [postman/HMS_Case_Study_Collection.json](postman/HMS_Case_Study_Collection.json).
