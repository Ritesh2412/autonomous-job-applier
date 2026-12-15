package com.example.autonomous_job_applier.entity;


import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "screening_qa_bank")
public class ScreeningQaBank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String questionPattern;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answerText;

    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getQuestionPattern() { return questionPattern; }
    public void setQuestionPattern(String questionPattern) { this.questionPattern = questionPattern; }
    public String getAnswerText() { return answerText; }
    public void setAnswerText(String answerText) { this.answerText = answerText; }
    public Instant getUpdatedAt() { return updatedAt; }
}
