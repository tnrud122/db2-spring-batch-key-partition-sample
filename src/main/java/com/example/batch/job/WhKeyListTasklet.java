package com.example.batch.job;

import com.example.batch.mapper.KeySourceMapper;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.repeat.RepeatStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WhKeyListTasklet implements Tasklet {

    private final KeySourceMapper keySourceMapper;

    public WhKeyListTasklet(KeySourceMapper keySourceMapper) {
        this.keySourceMapper = keySourceMapper;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        String batchTime = (String) chunkContext.getStepContext().getJobParameters().get("batchTime");

        Map<String, Object> params = new HashMap<>();
        params.put("batchTime", batchTime);

        List<String> keys = keySourceMapper.selectWhKeysByBatchTime(params);

        ExecutionContext jobCtx = contribution.getStepExecution().getJobExecution().getExecutionContext();
        jobCtx.put("whKeys", keys);

        return RepeatStatus.FINISHED;
    }
}
