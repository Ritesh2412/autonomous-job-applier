package com.example.autonomous_job_applier.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AsyncExecutorConfig {

    @Bean(destroyMethod = "close")
    public ExecutorService pipelineExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
