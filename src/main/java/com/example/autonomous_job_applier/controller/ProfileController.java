package com.example.autonomous_job_applier.controller;


import com.example.autonomous_job_applier.entity.CandidateProfile;
import com.example.autonomous_job_applier.repository.CandidateProfileRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final CandidateProfileRepository profileRepo;

    public ProfileController(CandidateProfileRepository profileRepo) {
        this.profileRepo = profileRepo;
    }

    @GetMapping
    public ResponseEntity<CandidateProfile> getProfile() {
        return profileRepo.findById(1L)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    public ResponseEntity<CandidateProfile> saveOrUpdateProfile(@RequestBody CandidateProfile incoming) {
        incoming.setId(1L);
        return ResponseEntity.ok(profileRepo.save(incoming));
    }
}
