package com.hms.appointment.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public class RescheduleRequest {
    private Long newAvailabilitySlotId;
    private LocalDate newDate;
    private LocalTime newStartTime;
    private LocalTime newEndTime;
    private String reason;

    public Long getNewAvailabilitySlotId() { return newAvailabilitySlotId; }
    public void setNewAvailabilitySlotId(Long newAvailabilitySlotId) { this.newAvailabilitySlotId = newAvailabilitySlotId; }

    public LocalDate getNewDate() { return newDate; }
    public void setNewDate(LocalDate newDate) { this.newDate = newDate; }

    public LocalTime getNewStartTime() { return newStartTime; }
    public void setNewStartTime(LocalTime newStartTime) { this.newStartTime = newStartTime; }

    public LocalTime getNewEndTime() { return newEndTime; }
    public void setNewEndTime(LocalTime newEndTime) { this.newEndTime = newEndTime; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
