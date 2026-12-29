# End-to-End Verification Script for the HMS Case Study Scenario:
# 1. Patient registers (AuthService -> auto-creates PatientService profile + welcome notification)
# 2. Patient logs in & searches for an available doctor (DoctorService)
# 3. Patient books an appointment (AppointmentService -> reserves slot, sends notification, logs history)
# 4. Doctor logs in, marks consultation IN_CONSULTATION, creates Electronic Medical Record (MedicalRecordService)
# 5. Doctor issues a Prescription with medications (MedicalRecordService -> notifies patient, logs history)
# 6. Consultation completed (AppointmentService -> auto-generates invoice in BillingService)
# 7. Patient pays invoice (BillingService -> updates balance & status to PAID, sends receipt notification)
# 8. Verify Notifications (NotificationService) and unified Patient History (PatientService)

param(
    [int]$AuthPort = 8081
)

$ErrorActionPreference = "Stop"
$stamp = Get-Date -Format "yyyyMMddHHmmss"
$patientEmail = "patient.$stamp@hms.local"

Write-Host "=== 1. Registering New Patient ($patientEmail) ===" -ForegroundColor Cyan
$regBody = @{
    fullName = "Rohan Verma"
    email = $patientEmail
    password = "Patient@123"
    phone = "+91-9876543210"
    role = "PATIENT"
    dateOfBirth = "1994-05-14"
    gender = "MALE"
    bloodGroup = "O+"
    address = "42 MG Road, Bengaluru"
    emergencyContactName = "Sneha Verma"
    emergencyContactPhone = "+91-9876500000"
    allergies = "Penicillin"
} | ConvertTo-Json
$reg = Invoke-RestMethod -Method Post -Uri "http://localhost:$AuthPort/api/auth/register" -ContentType "application/json" -Body $regBody
$patientToken = $reg.token
$patientId = $reg.patientId
Write-Host "Registered userId=$($reg.userId), patientId=$patientId" -ForegroundColor Green

Write-Host "=== 2. Searching Available Cardiologists ===" -ForegroundColor Cyan
$available = Invoke-RestMethod -Method Get -Uri "http://localhost:8083/api/doctors/available?specialization=Cardio"
$doctor = $available[0].doctor
$slot = $available[0].openSlots[0]
Write-Host "Found Dr. $($doctor.firstName) $($doctor.lastName), slotId=$($slot.id) on $($slot.availableDate) $($slot.startTime)-$($slot.endTime)" -ForegroundColor Green

Write-Host "=== 3. Booking Appointment ===" -ForegroundColor Cyan
$apptBody = @{
    patientId = $patientId
    doctorId = $doctor.id
    availabilitySlotId = $slot.id
    reasonForVisit = "Chest tightness and routine ECG checkup"
    symptoms = "Mild fatigue on exertion"
} | ConvertTo-Json
$apptHeaders = @{ Authorization = "Bearer $patientToken" }
$appt = Invoke-RestMethod -Method Post -Uri "http://localhost:8084/api/appointments" -Headers $apptHeaders -ContentType "application/json" -Body $apptBody
Write-Host "Booked appointment $($appt.appointmentNumber) (id=$($appt.id), status=$($appt.status))" -ForegroundColor Green

Write-Host "=== 4. Doctor Login & Consultation ===" -ForegroundColor Cyan
$docLogin = Invoke-RestMethod -Method Post -Uri "http://localhost:$AuthPort/api/auth/login" -ContentType "application/json" -Body (@{
    email = "ananya.rao@hms.local"
    password = "Doctor@123"
} | ConvertTo-Json)
$docHeaders = @{ Authorization = "Bearer $($docLogin.token)" }

Invoke-RestMethod -Method Patch -Uri "http://localhost:8084/api/appointments/$($appt.id)/status" -Headers $docHeaders -ContentType "application/json" -Body (@{
    status = "IN_CONSULTATION"
} | ConvertTo-Json) | Out-Null

$emrBody = @{
    patientId = $patientId
    doctorId = $doctor.id
    appointmentId = $appt.id
    chiefComplaint = "Mild chest tightness"
    symptoms = "Exertional fatigue"
    diagnosis = "Mild essential hypertension"
    vitalSigns = "BP 138/88 mmHg, HR 78 bpm, SpO2 99%, Temp 98.4 F"
    treatmentPlan = "Low-sodium diet, daily brisk walk, antihypertensive therapy"
    labNotes = "Lipid panel & resting ECG advised"
    followUpInstructions = "Review BP log after 2 weeks"
} | ConvertTo-Json
$emr = Invoke-RestMethod -Method Post -Uri "http://localhost:8085/api/medical-records" -Headers $docHeaders -ContentType "application/json" -Body $emrBody
Write-Host "Created EMR $($emr.recordNumber) (id=$($emr.id))" -ForegroundColor Green

Write-Host "=== 5. Issuing Prescription ===" -ForegroundColor Cyan
$rxBody = @{
    medicalRecordId = $emr.id
    appointmentId = $appt.id
    patientId = $patientId
    patientEmail = $patientEmail
    doctorId = $doctor.id
    doctorName = "Dr. $($doctor.firstName) $($doctor.lastName)"
    diagnosisSummary = "Mild essential hypertension"
    generalInstructions = "Take medicines after breakfast. Monitor blood pressure twice daily."
    items = @(
        @{
            medicationName = "Amlodipine"
            dosage = "5 mg"
            frequency = "Once daily"
            durationDays = 30
            route = "ORAL"
            quantity = 30
            instructions = "Morning after food"
        },
        @{
            medicationName = "Aspirin"
            dosage = "75 mg"
            frequency = "Once daily"
            durationDays = 30
            route = "ORAL"
            quantity = 30
            instructions = "After lunch"
        }
    )
} | ConvertTo-Json -Depth 5
$rx = Invoke-RestMethod -Method Post -Uri "http://localhost:8085/api/prescriptions" -Headers $docHeaders -ContentType "application/json" -Body $rxBody
Write-Host "Issued Prescription $($rx.prescriptionNumber) with $($rx.items.Count) medications" -ForegroundColor Green

Write-Host "=== 6. Completing Appointment (Triggers Auto-Billing) ===" -ForegroundColor Cyan
$doneAppt = Invoke-RestMethod -Method Post -Uri "http://localhost:8084/api/appointments/$($appt.id)/complete" -Headers $docHeaders -ContentType "application/json" -Body (@{
    consultationNotes = "Consultation completed. EMR and prescription issued."
} | ConvertTo-Json)
Write-Host "Appointment status: $($doneAppt.status)" -ForegroundColor Green

Write-Host "=== 7. Paying Generated Invoice ===" -ForegroundColor Cyan
$bill = Invoke-RestMethod -Method Get -Uri "http://localhost:8086/api/bills/appointment/$($appt.id)" -Headers $apptHeaders
$paidBill = Invoke-RestMethod -Method Post -Uri "http://localhost:8086/api/bills/$($bill.id)/payments" -Headers $apptHeaders -ContentType "application/json" -Body (@{
    amount = $bill.balanceDue
    paymentMethod = "UPI"
    notes = "Paid by patient after consultation"
} | ConvertTo-Json)
Write-Host "Invoice $($paidBill.invoiceNumber) status=$($paidBill.status), paid=$($paidBill.paidAmount), balance=$($paidBill.balanceDue)" -ForegroundColor Green

Write-Host "=== 8. Checking Notifications & Full Patient History ===" -ForegroundColor Cyan
$notifications = Invoke-RestMethod -Method Get -Uri "http://localhost:8087/api/notifications/patient/$patientId" -Headers $apptHeaders
$history = Invoke-RestMethod -Method Get -Uri "http://localhost:8082/api/patients/$patientId/history" -Headers $apptHeaders

Write-Host "Notifications sent: $($notifications.Count)" -ForegroundColor Green
Write-Host "Patient History -> TimelineEvents=$($history.timelineEvents.Count), Appointments=$($history.appointments.Count), EMRs=$($history.medicalRecords.Count), Prescriptions=$($history.prescriptions.Count), Bills=$($history.bills.Count)" -ForegroundColor Green
Write-Host ""
Write-Host "CASE STUDY SCENARIO COMPLETED SUCCESSFULLY!" -ForegroundColor Green
