package com.hms.auth.dto;

public class TokenValidationResponse {
    private boolean valid;
    private Long userId;
    private String email;
    private String fullName;
    private String role;

    public TokenValidationResponse() {}

    public TokenValidationResponse(boolean valid, Long userId, String email, String fullName, String role) {
        this.valid = valid;
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    public boolean isValid() { return valid; }
    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
}
