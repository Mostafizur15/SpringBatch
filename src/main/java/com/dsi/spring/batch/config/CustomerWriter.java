package com.dsi.spring.batch.config;

import com.dsi.spring.batch.entity.Customer;
import com.dsi.spring.batch.repository.CustomerRepository;
import jakarta.persistence.Column;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CustomerWriter implements ItemWriter<Customer> {

    @Autowired
    private CustomerRepository customerRepository;
    @Override
    public void write(Chunk<? extends Customer> chunk) throws Exception {
        System.out.println("Thread Name: " + Thread.currentThread().getName());
        System.out.println("Data : " + chunk.getItems().toString());
        customerRepository.saveAll(chunk);
    }
}
