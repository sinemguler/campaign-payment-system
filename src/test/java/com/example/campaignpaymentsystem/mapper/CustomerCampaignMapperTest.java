package com.example.campaignpaymentsystem.mapper;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerCampaignMapperTest {
    private CustomerCampaignMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new CustomerCampaignMapper();
    }

    @Test
    void toResponse_shouldMapCustomerCampaignToResponse() {
        Customer customer = new Customer();
        customer.setId(10L);

        Campaign campaign = new Campaign();
        campaign.setId(20L);

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setId(1L);
        customerCampaign.setCustomer(customer);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setJoinedAt(LocalDateTime.of(2026, 12, 7, 10, 0));
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);

        CustomerCampaignResponse response = mapper.toResponse(customerCampaign);

        assertEquals(1L, response.getId());
        assertEquals(10L, response.getCustomerId());
        assertEquals(20L, response.getCampaignId());
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 0), response.getJoinedAt());
        assertEquals(CustomerCampaignStatus.ACTIVE, response.getCustomerCampaignStatus());
    }

    @Test
    void toResponseList_shouldMapCustomerCampaignList() {
        Customer customer = new Customer();
        customer.setId(10L);

        Campaign campaign = new Campaign();
        campaign.setId(20L);

        CustomerCampaign first = new CustomerCampaign();
        first.setId(1L);
        first.setCustomer(customer);
        first.setCampaign(campaign);

        CustomerCampaign second = new CustomerCampaign();
        second.setId(2L);
        second.setCustomer(customer);
        second.setCampaign(campaign);

        List<CustomerCampaignResponse> responses =
                mapper.toResponseList(List.of(first, second));

        assertEquals(2, responses.size());
        assertEquals(1L, responses.get(0).getId());
        assertEquals(2L, responses.get(1).getId());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsEmpty() {
        List<CustomerCampaignResponse> responses =
                mapper.toResponseList(List.of());

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsNull() {
        List<CustomerCampaignResponse> responses =
                mapper.toResponseList(null);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }
}
