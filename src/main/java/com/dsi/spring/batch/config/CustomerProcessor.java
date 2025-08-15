package com.dsi.spring.batch.config;

import com.dsi.spring.batch.entity.Customer;
import org.springframework.batch.item.ItemProcessor;

public class CustomerProcessor implements ItemProcessor<Customer, Customer> {

    @Override
    public Customer process(Customer customer) throws Exception {
        System.out.println("Processing customer " + customer.getId() + " on thread: " + Thread.currentThread().getName());
        /*if(customer.getCountry().equalsIgnoreCase("United States")) {
            return customer;
        }*/
        return customer;
    }
}
