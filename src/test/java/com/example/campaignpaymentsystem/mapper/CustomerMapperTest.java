package com.example.campaignpaymentsystem.mapper;
import com.example.campaignpaymentsystem.dto.request.CustomerRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerResponse;
import com.example.campaignpaymentsystem.entity.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerMapperTest {
    private CustomerMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new CustomerMapper();
    }

    @Test
    void toResponse_shouldMapCustomerToResponse() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test Customer");
        customer.setEmail("test@example.com");
        customer.setPhone("5551234567");
        customer.setAddress("Istanbul");
        customer.setBirthDate(LocalDate.of(1995, 5, 15));

        CustomerResponse response = mapper.toResponse(customer);

        assertEquals(1L, response.getId());
        assertEquals("Test Customer", response.getName());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("5551234567", response.getPhone());
        assertEquals("Istanbul", response.getAddress());
        assertEquals(LocalDate.of(1995, 5, 15), response.getBirthDate());
    }

    @Test
    void toEntity_shouldMapRequestToCustomer() {
        CustomerRequest request = new CustomerRequest();
        request.setName("Test Customer");
        request.setEmail("test@example.com");
        request.setPhone("5551234567");
        request.setAddress("Istanbul");
        request.setBirthDate(LocalDate.of(1995, 5, 15));

        Customer customer = mapper.toEntity(request);

        assertEquals("Test Customer", customer.getName());
        assertEquals("test@example.com", customer.getEmail());
        assertEquals("5551234567", customer.getPhone());
        assertEquals("Istanbul", customer.getAddress());
        assertEquals(LocalDate.of(1995, 5, 15), customer.getBirthDate());
    }

    @Test
    void updateEntity_shouldUpdateCustomerFields() {
        Customer customer = new Customer();
        customer.setName("Old Name");
        customer.setEmail("old@example.com");

        CustomerRequest request = new CustomerRequest();
        request.setName("New Name");
        request.setEmail("new@example.com");
        request.setPhone("5559876543");
        request.setAddress("Ankara");
        request.setBirthDate(LocalDate.of(1998, 8, 20));

        mapper.updateEntity(customer, request);

        assertEquals("New Name", customer.getName());
        assertEquals("new@example.com", customer.getEmail());
        assertEquals("5559876543", customer.getPhone());
        assertEquals("Ankara", customer.getAddress());
        assertEquals(LocalDate.of(1998, 8, 20), customer.getBirthDate());
    }

    @Test
    void toResponseList_shouldMapCustomerList() {
        Customer first = new Customer();
        first.setId(1L);
        first.setName("Customer 1");

        Customer second = new Customer();
        second.setId(2L);
        second.setName("Customer 2");

        List<CustomerResponse> responses =
                mapper.toResponseList(List.of(first, second));

        assertEquals(2, responses.size());
        assertEquals("Customer 1", responses.get(0).getName());
        assertEquals("Customer 2", responses.get(1).getName());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsEmpty() {
        List<CustomerResponse> responses = mapper.toResponseList(List.of());

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsNull() {
        List<CustomerResponse> responses = mapper.toResponseList(null);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }
}
