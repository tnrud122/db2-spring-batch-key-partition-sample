package com.example.batch.job;

import com.example.batch.domain.BaseRow;
import com.example.batch.domain.TargetRow;
import com.example.batch.mapper.KeySourceMapper;
import com.example.batch.mapper.TargetDataMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.batch.MyBatisBatchItemWriter;
import org.mybatis.spring.batch.MyBatisPagingItemReader;
import org.mybatis.spring.batch.builder.MyBatisBatchItemWriterBuilder;
import org.mybatis.spring.batch.builder.MyBatisPagingItemReaderBuilder;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.Flow;
import org.springframework.batch.core.job.flow.builder.FlowBuilder;
import org.springframework.batch.core.job.flow.support.FlowStep;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
public class KeyPartitionJobConfig {

    public static final String JOB_NAME = "whKeyPartitionJob";

    @Bean(name = JOB_NAME)
    public Job job(JobRepository jobRepository, Step resolveKeysStep, Step partitionByWhKeyStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(resolveKeysStep)
                .next(partitionByWhKeyStep)
                .build();
    }

    @Bean
    public Step resolveKeysStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            KeySourceMapper keySourceMapper
    ) {
        return new StepBuilder("resolveKeysStep", jobRepository)
                .tasklet(new WhKeyListTasklet(keySourceMapper), transactionManager)
                .build();
    }

    @Bean
    public Step partitionByWhKeyStep(
            JobRepository jobRepository,
            WhKeyListPartitioner partitioner,
            TaskExecutorPartitionHandler partitionHandler
    ) {
        return new StepBuilder("partitionByWhKeyStep", jobRepository)
                .partitioner("slaveFlowStep", partitioner)
                .partitionHandler(partitionHandler)
                .build();
    }

    @Bean
    public TaskExecutorPartitionHandler partitionHandler(
            Step slaveFlowStep,
            TaskExecutor partitionTaskExecutor,
            @Value("${app.thread.concurrency:8}") int gridSize
    ) {
        TaskExecutorPartitionHandler handler = new TaskExecutorPartitionHandler();
        handler.setStep(slaveFlowStep);
        handler.setTaskExecutor(partitionTaskExecutor);
        handler.setGridSize(gridSize);
        return handler;
    }

    @Bean
    public TaskExecutor partitionTaskExecutor(@Value("${app.thread.concurrency:8}") int concurrency) {
        SimpleAsyncTaskExecutor exec = new SimpleAsyncTaskExecutor("wh-partition-");
        exec.setConcurrencyLimit(concurrency);
        return exec;
    }

    @Bean
    @StepScope
    public WhKeyListPartitioner partitioner(@Value("#{jobExecutionContext['whKeys']}") List<String> whKeys) {
        return new WhKeyListPartitioner(whKeys);
    }

    // slave flow step
    @Bean
    public Step slaveFlowStep(JobRepository jobRepository, Flow slaveFlow) {
        FlowStep step = new FlowStep();
        step.setName("slaveFlowStep");
        step.setFlow(slaveFlow);
        step.setJobRepository(jobRepository);
        return step;
    }

    @Bean
    public Flow slaveFlow(Step slaveDeleteStep, Step slaveTransferStep) {
        return new FlowBuilder<Flow>("slaveFlow")
                .start(slaveDeleteStep)
                .next(slaveTransferStep)
                .build();
    }

    @Bean
    @StepScope
    public Step slaveDeleteStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            TargetDataMapper targetDataMapper,
            @Value("#{stepExecutionContext['whKey']}") String whKey
    ) {
        return new StepBuilder("slaveDeleteStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    targetDataMapper.deleteByWhKey(whKey);
                    return org.springframework.batch.repeat.RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    public Step slaveTransferStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            MyBatisPagingItemReader<BaseRow> baseReader,
            ItemProcessor<BaseRow, TargetRow> processor,
            MyBatisBatchItemWriter<TargetRow> writer,
            @Value("${app.chunk.size:1000}") int chunkSize
    ) {
        return new StepBuilder("slaveTransferStep", jobRepository)
                .<BaseRow, TargetRow>chunk(chunkSize, transactionManager)
                .reader(baseReader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    @StepScope
    public MyBatisPagingItemReader<BaseRow> baseReader(
            SqlSessionFactory sqlSessionFactory,
            @Value("#{stepExecutionContext['whKey']}") String whKey,
            @Value("${app.chunk.size:1000}") int pageSize
    ) {
        Map<String, Object> params = new HashMap<>();
        params.put("whKey", whKey);

        return new MyBatisPagingItemReaderBuilder<BaseRow>()
                .sqlSessionFactory(sqlSessionFactory)
                .queryId("com.example.batch.mapper.BaseDataMapper.selectByWhKeyPaged")
                .parameterValues(params)
                .pageSize(pageSize)
                .saveState(true)
                .build();
    }

    @Bean
    public ItemProcessor<BaseRow, TargetRow> processor() {
        return item -> new TargetRow(item.whKey(), item.pk1(), item.pk2(), item.payload(), LocalDateTime.now());
    }

    @Bean
    public MyBatisBatchItemWriter<TargetRow> writer(SqlSessionFactory sqlSessionFactory) {
        return new MyBatisBatchItemWriterBuilder<TargetRow>()
                .sqlSessionFactory(sqlSessionFactory)
                .statementId("com.example.batch.mapper.TargetDataMapper.upsert")
                .build();
    }
}
