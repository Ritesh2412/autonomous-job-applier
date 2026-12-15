package com.example.autonomous_job_applier;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class AutonomousJobApplierApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutonomousJobApplierApplication.class, args);
	}

}
