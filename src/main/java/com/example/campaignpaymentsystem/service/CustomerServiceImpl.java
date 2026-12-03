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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService{

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxEventService outboxEventService;
    private static final Logger log = LoggerFactory.getLogger(CustomerServiceImpl.class);

    @Override
    public CustomerResponse createCustomer(CustomerRequest customerRequest) {
        Customer customer = new Customer();
        customer.setName(customerRequest.getName());
        customer.setEmail(customerRequest.getEmail());
        customer.setAddress(customerRequest.getAddress());
        customer.setPhone(customerRequest.getPhone());
        customer.setBirthDate(customerRequest.getBirthDate());
        customer.setCreatedAt(LocalDateTime.now());
        customer.setUpdatedAt(LocalDateTime.now());

        Customer savedCustomer = customerRepository.save(customer);

        CustomerCreatedEvent customerCreatedEvent = CustomerCreatedEvent.builder()
                .customerId(savedCustomer.getId())
                .name(savedCustomer.getName())
                .email(savedCustomer.getEmail())
                .build();

        outboxEventService.saveEvent("CUSTOMER", "CUSTOMER_CREATED", KafkaTopics.CUSTOMER_CREATED, savedCustomer.getId().toString(), customerCreatedEvent);

        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    public CustomerResponse getCustomer(Long id) {
        String key = "customer:" + id;
        String cachedCustomer = null;

        try {
            cachedCustomer = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Redis cache could not be read for customer id: {}", id, e);
        }

        if (cachedCustomer != null) {
            try {
                return objectMapper.readValue(cachedCustomer, CustomerResponse.class);
            } catch (Exception e) {
                log.warn("Cached customer data could not be deserialized for customer id: {}", id, e);
            }
        }

        Optional<Customer> customerOptional = customerRepository.findById(id);
        if(customerOptional.isEmpty()){
            throw new CustomerNotFoundException("Customer not found");
        }
        Customer customer = customerOptional.get();

        CustomerResponse customerResponse = customerMapper.toResponse(customer);
        try {
            String json = objectMapper.writeValueAsString(customerResponse);
            redisTemplate.opsForValue().set(key, json, Duration.ofMinutes(10));
        } catch (Exception e) {
            log.warn("Customer data could not be cached for customer id: {}", id, e);
        }

        return customerResponse;
    }

    @Override
    public CustomerResponse updateCustomer(Long id, CustomerRequest customerRequest) {
        Optional<Customer> customerOptional = customerRepository.findById(id);

        if(customerOptional.isEmpty()){
            throw new CustomerNotFoundException("Customer not found");
        }

        Customer customer = customerOptional.get();

        customer.setName(customerRequest.getName());
        customer.setEmail(customerRequest.getEmail());
        customer.setPhone(customerRequest.getPhone());
        customer.setAddress(customerRequest.getAddress());
        customer.setBirthDate(customerRequest.getBirthDate());
        customer.setUpdatedAt(LocalDateTime.now());

        Customer updatedCustomer = customerRepository.save(customer);
        try {
            redisTemplate.delete("customer:" + id);
        } catch (Exception e) {
            log.warn("Customer cache could not be invalidated for customer id: {}", id, e);
        }
        return customerMapper.toResponse(updatedCustomer);

    }

    @Override
    public void deleteCustomer(Long id) {
    Optional<Customer> customerOptional = customerRepository.findById(id);

    if(customerOptional.isEmpty()){
        throw new CustomerNotFoundException("Customer not found");
    }

    customerRepository.deleteById(id);
        try {
            redisTemplate.delete("customer:" + id);
        } catch (Exception e) {
            log.warn("Customer cache could not be invalidated for customer id: {}", id, e);
        }
    }

    @Override
    public List<CustomerResponse> getAllCustomers() {
        List<Customer> customers = customerRepository.findAll();
        List<CustomerResponse> customerResponses = new ArrayList<>();

        for(Customer customer : customers){
            customerResponses.add(customerMapper.toResponse(customer));
        }


        return customerResponses;
    }

}
