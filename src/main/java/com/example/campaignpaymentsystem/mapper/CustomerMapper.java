package com.example.campaignpaymentsystem.mapper;

import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class CustomerMapper {
    
    public CustomerResponse toResponse(Customer customer){
        CustomerResponse customerResponse = new CustomerResponse();

        customerResponse.setId(customer.getId());
        customerResponse.setName(customer.getName());
        customerResponse.setEmail(customer.getEmail());
        customerResponse.setPhone(customer.getPhone());
        customerResponse.setAddress(customer.getAddress());
        customerResponse.setBirthDate(customer.getBirthDate());
        customerResponse.setCreatedAt(customer.getCreatedAt());
        customerResponse.setUpdatedAt(customer.getUpdatedAt());

        return customerResponse;
    }

    public Customer toEntity(CustomerRequest customerRequest){
        Customer customer = new Customer();
        customer.setName(customerRequest.getName());
        customer.setEmail(customerRequest.getEmail());
        customer.setAddress(customerRequest.getAddress());
        customer.setPhone(customerRequest.getPhone());
        customer.setBirthDate(customerRequest.getBirthDate());
        return customer;
    }

    public void updateEntity(Customer customer, CustomerRequest customerRequest){
        customer.setName(customerRequest.getName());
        customer.setEmail(customerRequest.getEmail());
        customer.setPhone(customerRequest.getPhone());
        customer.setAddress(customerRequest.getAddress());
        customer.setBirthDate(customerRequest.getBirthDate());
    }

    public List<CustomerResponse> toResponseList(List<Customer> customers){
        if(customers == null || customers.isEmpty()){
            return Collections.emptyList();
        }
        return customers.stream().map(this::toResponse).toList();
    }
}
