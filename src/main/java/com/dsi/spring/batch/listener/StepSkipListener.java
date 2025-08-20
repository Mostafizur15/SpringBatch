package com.dsi.spring.batch.listener;

import com.dsi.spring.batch.entity.Customer;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
@Slf4j
public class StepSkipListener implements SkipListener<Customer,Customer> {
    // we can also use StemExecution object then populate the field and return it to the user.
    //or use log.

    public StepSkipListener() {
        log.info("StepSkipListener bean created ✅");
    }

    //This listen item reader
    public void onSkipInRead(Throwable t) {
        System.out.println("StepSkipListener onSkipInRead");
        log.info("Failure on read {}",t.getMessage());
    }

    //This listen item writer
    public void onSkipInWrite(Customer item, Throwable t) {
        System.out.println("StepSkipListener onSkipInWrite");
        log.info("Failure on write {}, {}",t.getMessage(),item);
    }
    //This listen item processor
    @SneakyThrows
    public void onSkipInProcess(Customer customer, Throwable t) {
        System.out.println("StepSkipListener onSkipInProcess");
        log.info("Failure on process during item {} which is skipped due to exception {}",
                new ObjectMapper().writeValueAsString(customer), t.getMessage());
    }
}
