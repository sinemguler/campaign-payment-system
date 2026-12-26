package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CustomerCampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CustomerCampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.entity.Customer;
import com.example.campaignpaymentsystem.entity.CustomerCampaign;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import com.example.campaignpaymentsystem.enums.CustomerCampaignStatus;
import com.example.campaignpaymentsystem.event.CustomerJoinedCampaignEvent;
import com.example.campaignpaymentsystem.exception.CampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.CustomerCampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.CustomerNotFoundException;
import com.example.campaignpaymentsystem.exception.InvalidCustomerCampaignException;
import com.example.campaignpaymentsystem.mapper.CustomerCampaignMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CampaignRepository;
import com.example.campaignpaymentsystem.repository.CustomerCampaignRepository;
import com.example.campaignpaymentsystem.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerCampaignServiceImplTest {
    @Mock
    private  CustomerCampaignRepository customerCampaignRepository;
    @Mock
    private  CustomerRepository customerRepository;
    @Mock
    private  CampaignRepository campaignRepository;
    @Mock
    private  CustomerCampaignMapper customerCampaignMapper;
    @Mock
    private OutboxEventService outboxEventService;
    @InjectMocks
    private CustomerCampaignServiceImpl customerCampaignService;

    @Test
    void joinCampaign_shouldJoinCampaignSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("test@example.com");
        customer.setPhone("5551112233");
        customer.setBirthDate(LocalDate.of(1995, 5, 10));

        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(20);
        campaign.setMaxAge(80);
        campaign.setStartDate(LocalDate.now().minusDays(1));
        campaign.setEndDate(LocalDate.now().plusDays(30));
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setId(1L);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setCustomer(customer);
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        customerCampaign.setJoinedAt(LocalDateTime.now());

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCampaignId(campaign.getId());
        expectedResponse.setCustomerId(customer.getId());
        expectedResponse.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        expectedResponse.setJoinedAt(LocalDateTime.now());

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(customerCampaignRepository.existsByCustomerIdAndCampaignId(1L,1L)).thenReturn(Boolean.FALSE);
        when(customerCampaignRepository.save(any(CustomerCampaign.class))).thenReturn(customerCampaign);
        when(customerCampaignMapper.toResponse(customerCampaign))
                .thenReturn(expectedResponse);

        CustomerCampaignResponse result = customerCampaignService.joinCampaign(customerCampaignRequest);

        assertEquals(expectedResponse.getCampaignId(), result.getCampaignId());
        assertEquals(expectedResponse.getCustomerId(), result.getCustomerId());
        assertEquals(expectedResponse.getCustomerCampaignStatus(), result.getCustomerCampaignStatus());

        verify(customerCampaignRepository).existsByCustomerIdAndCampaignId(1L,1L);
        verify(customerCampaignRepository)
                .save(any(CustomerCampaign.class));
        verify(customerCampaignMapper).toResponse(customerCampaign);
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CustomerJoinedCampaignEvent.class)
        );
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCustomerNotFound(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);

        Customer customer = new Customer();
        customer.setId(999L);

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerNotFoundException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCampaignNotFound(){
        Campaign campaign = new Campaign();
        campaign.setId(999L);

        Customer customer = new Customer();
        customer.setId(1L);

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CampaignNotFoundException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCampaignIsNotActive(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.PASSIVE);

        Customer customer = new Customer();
        customer.setId(1L);

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        assertThrows(InvalidCustomerCampaignException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCampaignIsNotAvailable(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(10));
        campaign.setEndDate(LocalDate.now().minusDays(1));

        Customer customer = new Customer();
        customer.setId(1L);

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        assertThrows(InvalidCustomerCampaignException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCustomerIsBelowMinimumAge(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setMinAge(18);
        campaign.setMaxAge(20);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setBirthDate(LocalDate.now().minusYears(17));

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        assertThrows(InvalidCustomerCampaignException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCustomerIsAboveMaximumAge(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setMinAge(18);
        campaign.setMaxAge(20);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setBirthDate(LocalDate.now().minusYears(30));

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        assertThrows(InvalidCustomerCampaignException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCustomerAlreadyJoined(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setMinAge(18);
        campaign.setMaxAge(65);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setBirthDate(LocalDate.of(1995,10,1));

        CustomerCampaignRequest customerCampaignRequest = new CustomerCampaignRequest();
        customerCampaignRequest.setCampaignId(campaign.getId());
        customerCampaignRequest.setCustomerId(customer.getId());
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(customerCampaignRepository.existsByCustomerIdAndCampaignId(1L,1L)).thenReturn(Boolean.TRUE);
        assertThrows(InvalidCustomerCampaignException.class, () -> customerCampaignService.joinCampaign(customerCampaignRequest));
    }

    @Test
    void getCustomerCampaign_shouldReturnCustomerCampaignSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("test@example.com");
        customer.setPhone("5551112233");
        customer.setBirthDate(LocalDate.of(1995, 5, 10));

        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(20);
        campaign.setMaxAge(80);
        campaign.setStartDate(LocalDate.of(2026,10,1));
        campaign.setEndDate(LocalDate.of(2026,10,30));
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setId(1L);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setCustomer(customer);
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        customerCampaign.setJoinedAt(LocalDateTime.now());

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCampaignId(campaign.getId());
        expectedResponse.setCustomerId(customer.getId());
        expectedResponse.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        expectedResponse.setJoinedAt(LocalDateTime.now());

        when(customerCampaignRepository.findById(1L)).thenReturn(Optional.of(customerCampaign));
        when(customerCampaignMapper.toResponse(customerCampaign))
                .thenReturn(expectedResponse);

        CustomerCampaignResponse result = customerCampaignService.getCustomerCampaign(1L);

        assertEquals(expectedResponse.getCampaignId(), result.getCampaignId());
        assertEquals(expectedResponse.getCustomerId(), result.getCustomerId());

        verify(customerCampaignRepository).findById(1L);
        verify(customerCampaignMapper).toResponse(customerCampaign);
    }

    @Test
    void getCustomerCampaign_shouldThrowExceptionWhenCustomerCampaignNotFound(){
        when(customerCampaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerCampaignNotFoundException.class, () -> customerCampaignService.getCustomerCampaign(999L));
    }

    @Test
    void getAllCustomerCampaigns_shouldReturnAllCustomerCampaignsSuccessfully(){
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test User");
        customer.setEmail("test@example.com");
        customer.setPhone("5551112233");
        customer.setBirthDate(LocalDate.of(1995, 5, 10));

        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(20);
        campaign.setMaxAge(80);
        campaign.setStartDate(LocalDate.of(2026,10,1));
        campaign.setEndDate(LocalDate.of(2026,10,30));
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);

        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setId(1L);
        customerCampaign.setCampaign(campaign);
        customerCampaign.setCustomer(customer);
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        customerCampaign.setJoinedAt(LocalDateTime.now());
        List<CustomerCampaign> customerCampaignList = new ArrayList<>();
        customerCampaignList.add(customerCampaign);

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setCampaignId(campaign.getId());
        expectedResponse.setCustomerId(customer.getId());
        expectedResponse.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        expectedResponse.setJoinedAt(LocalDateTime.now());

        when(customerCampaignRepository.findAll()).thenReturn(customerCampaignList);
        when(customerCampaignMapper.toResponseList(customerCampaignList)).thenReturn(List.of(expectedResponse));

        List<CustomerCampaignResponse> result = customerCampaignService.getAllCustomerCampaigns();

        assertEquals(1, result.size());
        assertEquals(expectedResponse.getId(), result.getFirst().getId());
        assertEquals(expectedResponse.getCustomerCampaignStatus(), result.getFirst().getCustomerCampaignStatus());

        verify(customerCampaignRepository).findAll();
        verify(customerCampaignMapper).toResponseList(customerCampaignList);
    }

    @Test
    void deleteCustomerCampaign_shouldDeleteCustomerCampaignSuccessfully(){
        CustomerCampaign customerCampaign = new CustomerCampaign();
        customerCampaign.setId(1L);
        customerCampaign.setCustomerCampaignStatus(CustomerCampaignStatus.ACTIVE);
        customerCampaign.setJoinedAt(LocalDateTime.now());

        when(customerCampaignRepository.findById(1L)).thenReturn(Optional.of(customerCampaign));
        customerCampaignService.deleteCustomerCampaign(1L);

        verify(customerCampaignRepository).findById(1L);
        verify(customerCampaignRepository).deleteById(1L);
    }

    @Test
    void deleteCustomerCampaign_shouldThrowExceptionWhenCustomerCampaignNotFound(){
        when(customerCampaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CustomerCampaignNotFoundException.class, () -> customerCampaignService.deleteCustomerCampaign(999L));
        verify(customerCampaignRepository).findById(999L);
    }

    @Test
    void joinCampaign_shouldThrowExceptionWhenCampaignHasNotStarted() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().plusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(10));

        Customer customer = new Customer();
        customer.setId(1L);

        CustomerCampaignRequest request = new CustomerCampaignRequest();
        request.setCampaignId(campaign.getId());
        request.setCustomerId(customer.getId());

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));

        assertThrows(
                InvalidCustomerCampaignException.class,
                () -> customerCampaignService.joinCampaign(request)
        );
    }

    @Test
    void joinCampaign_shouldAllowCustomerWhenMinimumAgeIsNotSpecified() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setMinAge(null);
        campaign.setMaxAge(65);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setBirthDate(LocalDate.now().minusYears(25));

        CustomerCampaignRequest request = new CustomerCampaignRequest();
        request.setCampaignId(campaign.getId());
        request.setCustomerId(customer.getId());

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(customerCampaignRepository.existsByCustomerIdAndCampaignId(1L, 1L))
                .thenReturn(false);

        CustomerCampaign saved = new CustomerCampaign();
        saved.setId(1L);
        saved.setCustomer(customer);
        saved.setCampaign(campaign);

        when(customerCampaignRepository.save(any(CustomerCampaign.class)))
                .thenReturn(saved);

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();

        when(customerCampaignMapper.toResponse(saved)).thenReturn(expectedResponse);

        CustomerCampaignResponse result = customerCampaignService.joinCampaign(request);

        assertEquals(expectedResponse, result);

        verify(customerCampaignRepository).save(any(CustomerCampaign.class));
        verify(outboxEventService).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CustomerJoinedCampaignEvent.class)
        );
    }

    @Test
    void joinCampaign_shouldAllowCustomerWhenMaximumAgeIsNotSpecified() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);
        campaign.setStartDate(LocalDate.now().minusDays(5));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setMinAge(18);
        campaign.setMaxAge(null);

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setBirthDate(LocalDate.now().minusYears(70));

        CustomerCampaignRequest request = new CustomerCampaignRequest();
        request.setCampaignId(campaign.getId());
        request.setCustomerId(customer.getId());

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(customerCampaignRepository.existsByCustomerIdAndCampaignId(1L, 1L))
                .thenReturn(false);

        CustomerCampaign saved = new CustomerCampaign();
        saved.setId(1L);
        saved.setCustomer(customer);
        saved.setCampaign(campaign);

        when(customerCampaignRepository.save(any(CustomerCampaign.class)))
                .thenReturn(saved);

        CustomerCampaignResponse expectedResponse = new CustomerCampaignResponse();

        when(customerCampaignMapper.toResponse(saved)).thenReturn(expectedResponse);

        CustomerCampaignResponse result = customerCampaignService.joinCampaign(request);

        assertEquals(expectedResponse, result);

        verify(customerCampaignRepository).save(any(CustomerCampaign.class));
        verify(outboxEventService).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CustomerJoinedCampaignEvent.class)
        );
    }
}
