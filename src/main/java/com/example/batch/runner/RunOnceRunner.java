package com.example.batch.runner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class RunOnceRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RunOnceRunner.class);

    private final JobOperator jobOperator;

    public RunOnceRunner(JobOperator jobOperator) {
        this.jobOperator = jobOperator;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!args.containsOption("run.job")) return;

        String jobName = args.getOptionValues("run.job").get(0);
        String batchTime = args.containsOption("batchTime") ? args.getOptionValues("batchTime").get(0) : null;
        if (batchTime == null) throw new IllegalArgumentException("--batchTime is required");

        JobParameters params = new JobParametersBuilder()
                .addString("batchTime", batchTime)
                .addString("runAt", LocalDateTime.now().toString())
                .toJobParameters();

        log.info("Start job={} params={}", jobName, params);
        jobOperator.start(jobName, params);
    }
}
