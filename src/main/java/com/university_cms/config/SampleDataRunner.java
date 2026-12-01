package com.university_cms.config;

import com.university_cms.service.sampledata.SampleDataGenerator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Fills an empty database with sample data when the application starts with the "create-sample-data" profile
 * (e.g. {@code ./mvnw spring-boot:run -Dspring-boot.run.profiles=create-sample-data}).
 * Without this profile (production, tests) the runner does not exist, so no sample data is added.
 * Runs after the application context is ready, so the Flyway migrations have already been applied.
 */
@Component
@Profile("create-sample-data")
public class SampleDataRunner implements ApplicationRunner {

    private final SampleDataGenerator sampleDataGenerator;

    public SampleDataRunner(SampleDataGenerator sampleDataGenerator) {
        this.sampleDataGenerator = sampleDataGenerator;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        sampleDataGenerator.generateIfEmpty(LocalDate.now(ZoneId.systemDefault()));
    }

}
