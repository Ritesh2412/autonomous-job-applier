package com.example.autonomous_job_applier.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "job_listings",
        uniqueConstraints = @UniqueConstraint(name = "uk_job_listings_url", columnNames = "job_url")
)
public class JobListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String sourcePlatform;

    @Column(nullable = false)
    private String companyName;

    @Column(nullable = false)
    private String roleTitle;

    private String location;

    @Column(name = "job_url", nullable = false, length = 512)
    private String jobUrl;

    @Column(columnDefinition = "LONGTEXT")
    private String jobDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private JobStatus status;

    private Integer matchScore;

    @Column(columnDefinition = "TEXT")
    private String statusNotes;

    @Column(length = 512)
    private String tailoredResumePath;

    @Column(length = 512)
    private String proofScreenshotPath;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public String getSourcePlatform() { return sourcePlatform; }
    public void setSourcePlatform(String sourcePlatform) { this.sourcePlatform = sourcePlatform; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getJobUrl() { return jobUrl; }
    public void setJobUrl(String jobUrl) { this.jobUrl = jobUrl; }
    public String getJobDescription() { return jobDescription; }
    public void setJobDescription(String jobDescription) { this.jobDescription = jobDescription; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public Integer getMatchScore() { return matchScore; }
    public void setMatchScore(Integer matchScore) { this.matchScore = matchScore; }
    public String getStatusNotes() { return statusNotes; }
    public void setStatusNotes(String statusNotes) { this.statusNotes = statusNotes; }
    public String getTailoredResumePath() { return tailoredResumePath; }
    public void setTailoredResumePath(String tailoredResumePath) { this.tailoredResumePath = tailoredResumePath; }
    public String getProofScreenshotPath() { return proofScreenshotPath; }
    public void setProofScreenshotPath(String proofScreenshotPath) { this.proofScreenshotPath = proofScreenshotPath; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
