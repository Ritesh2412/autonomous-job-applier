package com.example.autonomous_job_applier.entity;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "candidate_profile")
public class CandidateProfile {

    @Id
    private Long id = 1L; // Single primary candidate record

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String location;

    private String linkedinUrl;
    private String githubUrl;
    private String portfolioUrl;

    @Column(nullable = false)
    private double yearsOfExperience; // e.g., 1.5

    @Column(nullable = false, length = 1000)
    private String primaryTechStack; // e.g., "Java, Spring Boot, Microservices, MariaDB, REST API, Docker"

    @Column(nullable = false, length = 500)
    private String targetRoles; // e.g., "Java Developer, Backend Engineer, Spring Boot Developer"

    @Column(columnDefinition = "TEXT")
    private String masterResumeSummary; // Detailed projects & achievements for PDF tailoring

    private String currentCtc;
    private String expectedCtc;
    private Integer noticePeriodDays;
    private String workAuthorization;

    @Column(nullable = false)
    private int minMatchScore = 75;

    @Column(nullable = false)
    private boolean autoSubmitEnabled = true;

    @Column(nullable = false)
    private String baseResumePath = "./resumes/base-resume.pdf";

    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
    public double getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(double yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
    public String getPrimaryTechStack() { return primaryTechStack; }
    public void setPrimaryTechStack(String primaryTechStack) { this.primaryTechStack = primaryTechStack; }
    public String getTargetRoles() { return targetRoles; }
    public void setTargetRoles(String targetRoles) { this.targetRoles = targetRoles; }
    public String getMasterResumeSummary() { return masterResumeSummary; }
    public void setMasterResumeSummary(String masterResumeSummary) { this.masterResumeSummary = masterResumeSummary; }
    public String getCurrentCtc() { return currentCtc; }
    public void setCurrentCtc(String currentCtc) { this.currentCtc = currentCtc; }
    public String getExpectedCtc() { return expectedCtc; }
    public void setExpectedCtc(String expectedCtc) { this.expectedCtc = expectedCtc; }
    public Integer getNoticePeriodDays() { return noticePeriodDays; }
    public void setNoticePeriodDays(Integer noticePeriodDays) { this.noticePeriodDays = noticePeriodDays; }
    public String getWorkAuthorization() { return workAuthorization; }
    public void setWorkAuthorization(String workAuthorization) { this.workAuthorization = workAuthorization; }
    public int getMinMatchScore() { return minMatchScore; }
    public void setMinMatchScore(int minMatchScore) { this.minMatchScore = minMatchScore; }
    public boolean isAutoSubmitEnabled() { return autoSubmitEnabled; }
    public void setAutoSubmitEnabled(boolean autoSubmitEnabled) { this.autoSubmitEnabled = autoSubmitEnabled; }
    public String getBaseResumePath() { return baseResumePath; }
    public void setBaseResumePath(String baseResumePath) { this.baseResumePath = baseResumePath; }
    public Instant getUpdatedAt() { return updatedAt; }
}
