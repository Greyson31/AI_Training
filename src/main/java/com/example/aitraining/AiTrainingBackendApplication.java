package com.example.aitraining;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point.
 *
 * EnableAsync   -> lets TrainingService and BatchJobService run long jobs off the request thread.
 * EnableScheduling -> lets ModelHealthCheckJob run on a cron schedule.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class AiTrainingBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiTrainingBackendApplication.class, args);
    }
}
