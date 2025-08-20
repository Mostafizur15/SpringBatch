package com.dsi.spring.batch.config;

import com.dsi.spring.batch.entity.Customer;
import com.dsi.spring.batch.listener.StepSkipListener;
import com.dsi.spring.batch.partition.ColumnRangePartitioner;
import com.dsi.spring.batch.repository.CustomerRepository;
import lombok.AllArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.PartitionHandler;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableBatchProcessing  // For this application user want to enable batch processing.
@AllArgsConstructor
public class SpringBatchConfig {
    private CustomerRepository customerRepository;
    private CustomerWriter customerWriter;
    @Bean
    @StepScope
    public FlatFileItemReader<Customer> reader(
            @Value("#{stepExecutionContext[minValue]}") Integer startLine,
            @Value("#{stepExecutionContext[maxValue]}") Integer endLine){
        FlatFileItemReader<Customer> reader = new FlatFileItemReader<>() {
            private int currentLine = 0;

            @Override
            protected Customer doRead() throws Exception {
                Customer customer;
                while ((customer = super.doRead()) != null) {
                    currentLine++;
                    if (currentLine < startLine) {
                        continue;
                    } else if (currentLine > endLine) {
                        return null;
                    }
                    return customer;
                }
                return null;
            }
        };

        reader.setResource(new FileSystemResource("src/main/resources/customers.csv"));
        reader.setLinesToSkip(1); // skip header
        reader.setLineMapper(lineMapper());
        reader.setName("csv-reader");
        return reader;
    }

    private LineMapper<Customer> lineMapper() {
        DefaultLineMapper<Customer> lineMapper = new DefaultLineMapper<>();
        DelimitedLineTokenizer lineTokenizer = new DelimitedLineTokenizer();
        lineTokenizer.setDelimiter(",");
        lineTokenizer.setStrict(false);
        lineTokenizer.setNames("id", "firstname", "lastname", "email", "gender","contactNo","country","dob","age");
        // Now map this info to an object

        BeanWrapperFieldSetMapper<Customer> fieldSetMapper = new BeanWrapperFieldSetMapper<>();
        fieldSetMapper.setTargetType(Customer.class);
        lineMapper.setFieldSetMapper(fieldSetMapper);
        lineMapper.setLineTokenizer(lineTokenizer);
        return lineMapper;
    }
    @Bean
    public CustomerProcessor customerProcessor() {
        return new CustomerProcessor();
    }
    @Bean
    public Step slaveStep(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
        return new StepBuilder("slaveStep",jobRepository)
                .<Customer,Customer>chunk(4,transactionManager)
                .reader(reader(null,null))
                .processor(customerProcessor())
                .writer(customerWriter)
                .faultTolerant()
                //.skipLimit(100)//how many it will skip
                .skip(NumberFormatException.class)
                //.noSkip(IllegalArgumentException.class)//do not skip if it found
                .listener(skipListener())
                .skipPolicy(skipPolicy())
                .build();
    }
    @Bean
    public SkipPolicy skipPolicy() {
        return new ExceptionSkipPolicy();
    }
    @Bean
    public SkipListener<Customer,Customer> skipListener() {
        return new StepSkipListener();
    }
    @Bean
    public PartitionHandler partitionHandler(JobRepository jobRepository, PlatformTransactionManager transactionManager,Step slaveStep){
        TaskExecutorPartitionHandler partitionHandler = new TaskExecutorPartitionHandler();
        partitionHandler.setGridSize(4);
        partitionHandler.setTaskExecutor(taskExecutor());
        partitionHandler.setStep(slaveStep);
        return partitionHandler;
    }

    @Bean
    public ColumnRangePartitioner columnRangePartitioner(){
        return new ColumnRangePartitioner();
    }

    @Bean
    public Step masterStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,PartitionHandler partitionHandler) {
        return new StepBuilder("masterStep", jobRepository)
                .partitioner(slaveStep(jobRepository, transactionManager).getName(), columnRangePartitioner())
                .partitionHandler(partitionHandler)
                .build();
    }

    @Bean
    public Job runJob(JobRepository jobRepository, Step masterStep) {
        return new JobBuilder("importCustomers", jobRepository)
                .flow(masterStep)
                .end()
                .build();
    }
    @Bean
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(4);
        executor.initialize();
        return executor;
    }


}