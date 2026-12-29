package com.hms.doctor.dto;

public class DepartmentRequest {
    private String code;
    private String name;
    private String description;
    private String floorLocation;
    private Long headDoctorId;
    private Boolean active;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFloorLocation() { return floorLocation; }
    public void setFloorLocation(String floorLocation) { this.floorLocation = floorLocation; }

    public Long getHeadDoctorId() { return headDoctorId; }
    public void setHeadDoctorId(Long headDoctorId) { this.headDoctorId = headDoctorId; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
