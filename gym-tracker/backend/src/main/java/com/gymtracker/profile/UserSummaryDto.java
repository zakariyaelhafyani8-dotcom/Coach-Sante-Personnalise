package com.gymtracker.profile;

import java.time.LocalDateTime;
import java.util.List;

public class UserSummaryDto {
    private Long id;
    private String email;
    private String fullName;
    private Boolean enabled;
    private List<String> roles;
    private LocalDateTime createdAt;

    public UserSummaryDto() {}

    public UserSummaryDto(Long id, String email, String fullName, Boolean enabled, List<String> roles, LocalDateTime createdAt) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.enabled = enabled;
        this.roles = roles;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
