package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.kafka.KafkaTopics;
import com.example.campaignpaymentsystem.mapper.CustomerMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final CustomerCacheService customerCacheService;
    private final OutboxEventService outboxEventService;

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest customerRequest) {
        LocalDateTime now = LocalDateTime.now();
        Customer customer = customerMapper.toEntity(customerRequest);
        customer.setCreatedAt(now);
        customer.setUpdatedAt(now);

        Customer savedCustomer = customerRepository.save(customer);

        saveCustomerCreatedEventToOutbox(savedCustomer);
        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    public CustomerResponse getCustomer(Long id) {
        CustomerResponse cachedResponse = customerCacheService.getFromCache(id);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        Customer customer = findCustomerByIdOrThrow(id);

        CustomerResponse customerResponse = customerMapper.toResponse(customer);

        customerCacheService.saveToCache(id, customerResponse);

        return customerResponse;
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest customerRequest) {
        Customer customer = findCustomerByIdOrThrow(id);

        customerMapper.updateEntity(customer, customerRequest);
        customer.setUpdatedAt(LocalDateTime.now());

        Customer updatedCustomer = customerRepository.save(customer);

        customerCacheService.evictCacheAfterCommit(id);

        return customerMapper.toResponse(updatedCustomer);

    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        findCustomerByIdOrThrow(id);
        customerRepository.deleteById(id);
        customerCacheService.evictCacheAfterCommit(id);
    }

    @Override
    public List<CustomerResponse> getAllCustomers() {
        List<Customer> customers = customerRepository.findAll();

        return customerMapper.toResponseList(customers);
    }

    private void saveCustomerCreatedEventToOutbox(Customer customer) {
        CustomerCreatedEvent customerCreatedEvent = CustomerCreatedEvent.builder()
                .customerId(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .build();

        outboxEventService.saveEvent("CUSTOMER", "CUSTOMER_CREATED", KafkaTopics.CUSTOMER_CREATED, customer.getId().toString(), customerCreatedEvent);
    }

    private Customer findCustomerByIdOrThrow(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException("Customer not found"));
    }

}
