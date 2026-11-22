package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;

import java.util.List;

public interface CustomerService {

    CustomerResponse createCustomer(CustomerRequest customerRequest);

    CustomerResponse getCustomer(Long id);

    CustomerResponse updateCustomer(Long id, CustomerRequest customerRequest);

    void deleteCustomer(Long id);

    List<CustomerResponse> getAllCustomers();
}
