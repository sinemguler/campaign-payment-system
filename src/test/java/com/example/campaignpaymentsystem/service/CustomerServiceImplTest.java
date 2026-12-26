package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.event.CustomerCreatedEvent;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.mapper.CustomerMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Mock
    private CustomerCacheService customerCacheService;

    @Mock
    private OutboxEventService outboxEventService;

    @Test
    void createCustomer_shouldCreateCustomerSuccessfully() {
        //Arange
        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Test User");
        customerRequest.setEmail("test@example.com");
        customerRequest.setPhone("5551112233");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        Customer mappedCustomer = new Customer();
        mappedCustomer.setName("Test User");
        mappedCustomer.setEmail("test@example.com");
        mappedCustomer.setPhone("5551112233");
        mappedCustomer.setBirthDate(LocalDate.of(1995, 5, 10));

        Customer savedCustomer = new Customer();
        savedCustomer.setId(1L);
        savedCustomer.setName("Test User");
        savedCustomer.setEmail("test@example.com");
        savedCustomer.setPhone("5551112233");
        savedCustomer.setBirthDate(LocalDate.of(1995, 5, 10));

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test User");
        expectedResponse.setEmail("test@example.com");

        when(customerMapper.toEntity(customerRequest)).thenReturn(mappedCustomer);
        when(customerRepository.save(any(Customer.class))).thenReturn(savedCustomer);
        when(customerMapper.toResponse(savedCustomer)).thenReturn(expectedResponse);

        //Act
        CustomerResponse result = customerService.createCustomer(customerRequest);

        //Assert
        assertEquals(expectedResponse.getId(), result.getId());
        assertEquals(expectedResponse.getName(), result.getName());
        assertEquals(expectedResponse.getEmail(), result.getEmail());

        verify(customerMapper).toEntity(customerRequest);
        verify(customerRepository).save(any(Customer.class));
        verify(customerMapper).toResponse(savedCustomer);
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CustomerCreatedEvent.class)
        );

    }

    @Test
    void getCustomer_shouldReturnCustomerSuccessfully() {
        //Arange
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("test@example.com");

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test User");
        expectedResponse.setEmail("test@example.com");

        when(customerCacheService.getFromCache(1L)).thenReturn(null);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

        //Act
        CustomerResponse result = customerService.getCustomer(1L);

        //Assert
        assertEquals(expectedResponse.getId(), result.getId());
        assertEquals(expectedResponse.getName(), result.getName());
        assertEquals(expectedResponse.getEmail(), result.getEmail());

        verify(customerCacheService).getFromCache(1L);
        verify(customerRepository).findById(1L);
        verify(customerMapper).toResponse(customer);
        verify(customerCacheService).getFromCache(1L);
        verify(customerCacheService).saveToCache(1L, expectedResponse);
    }

    @Test
    void getCustomer_shouldThrowExceptionWhenCustomerNotFound() {
        when(customerCacheService.getFromCache(999L)).thenReturn(null);
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.getCustomer(999L)
        );

        verify(customerCacheService).getFromCache(999L);
        verify(customerRepository).findById(999L);
    }

    @Test
    void updateCustomer_shouldUpdateCustomerSuccessfully() {
        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Updated User");
        customerRequest.setEmail("updated@example.com");
        customerRequest.setPhone("5559998877");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Old User");
        customer.setEmail("old@example.com");
        customer.setPhone("5551112233");
        customer.setBirthDate(LocalDate.of(1995, 5, 10));

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Updated User");
        expectedResponse.setEmail("updated@example.com");

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(expectedResponse);

        CustomerResponse result = customerService.updateCustomer(1L, customerRequest);

        assertEquals(1L, result.getId());
        assertEquals("Updated User", result.getName());
        assertEquals("updated@example.com", result.getEmail());

        verify(customerRepository).findById(1L);
        verify(customerRepository).save(customer);
        verify(customerMapper).toResponse(customer);
        verify(customerCacheService).evictCacheAfterCommit(1L);
        verify(customerMapper).updateEntity(customer, customerRequest);
    }

    @Test
    void updateCustomer_shouldThrowExceptionWhenCustomerNotFound() {
        CustomerRequest customerRequest = new CustomerRequest();
        customerRequest.setName("Updated User");
        customerRequest.setEmail("updated@example.com");
        customerRequest.setPhone("5559998877");
        customerRequest.setBirthDate(LocalDate.of(1995, 5, 10));

        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerNotFoundException.class, () -> customerService.updateCustomer(999L, customerRequest));

        verify(customerRepository).findById(999L);
    }

    @Test
    void deleteCustomer_shouldDeleteCustomerSuccessfully() {
        Customer customer = new Customer();
        customer.setId(1L);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        customerService.deleteCustomer(1L);

        verify(customerRepository).findById(1L);
        verify(customerRepository).deleteById(1L);
        verify(customerCacheService).evictCacheAfterCommit(1L);
    }

    @Test
    void deleteCustomer_shouldThrowExceptionWhenCustomerNotFound() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerNotFoundException.class, () -> customerService.deleteCustomer(999L));
        verify(customerRepository).findById(999L);
    }

    @Test
    void getAllCustomers_shouldReturnAllCustomersSuccessfully() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("test@example.com");
        customer.setPhone("5551112233");
        customer.setBirthDate(LocalDate.of(1995, 5, 10));
        List<Customer> customerList = new ArrayList<>();
        customerList.add(customer);

        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test User");
        expectedResponse.setEmail("test@example.com");

        when(customerRepository.findAll()).thenReturn(customerList);
        when(customerMapper.toResponseList(customerList)).thenReturn(List.of(expectedResponse));

        List<CustomerResponse> result = customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals(expectedResponse.getId(), result.getFirst().getId());
        assertEquals(expectedResponse.getName(), result.getFirst().getName());

        verify(customerRepository).findAll();
        verify(customerMapper).toResponseList(customerList);
    }

    @Test
    void getCustomer_shouldReturnCachedCustomer() {
        CustomerResponse expectedResponse = new CustomerResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Cached User");
        expectedResponse.setEmail("cached@example.com");

        when(customerCacheService.getFromCache(1L))
                .thenReturn(expectedResponse);

        CustomerResponse result = customerService.getCustomer(1L);

        assertEquals(expectedResponse, result);

        verify(customerCacheService).getFromCache(1L);
        verify(customerRepository, never()).findById(anyLong());
        verify(customerMapper, never()).toResponse(any(Customer.class));
        verify(customerCacheService, never()).saveToCache(anyLong(), any());
    }
}
