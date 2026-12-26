package com.example.campaignpaymentsystem.service;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.event.CampaignCreatedEvent;
import com.example.campaignpaymentsystem.exception.CampaignNotFoundException;
import com.example.campaignpaymentsystem.exception.InvalidCampaignException;
import com.example.campaignpaymentsystem.mapper.CampaignMapper;
import com.example.campaignpaymentsystem.outbox.OutboxEventService;
import com.example.campaignpaymentsystem.repository.CampaignRepository;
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
public class CampaignServiceImplTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private CampaignMapper campaignMapper;

    @Mock
    private OutboxEventService outboxEventService;

    @Mock
    private CampaignCacheService campaignCacheService;

    @InjectMocks
    private CampaignServiceImpl campaignService;

    @Test
    void createCampaign_shouldCreateCampaignSuccessfully(){

        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Test Campaign");
        campaignRequest.setDescription("Test Campaign Description");
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(25);
        campaignRequest.setStartDate(LocalDate.of(2026,10,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));

        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(18);
        campaign.setMaxAge(25);
        campaign.setStartDate(LocalDate.of(2026,10,1));
        campaign.setEndDate(LocalDate.of(2026,10,30));

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test Campaign");
        expectedResponse.setDescription("Test Campaign Description");

        when(campaignRepository.save(any(Campaign.class))).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(expectedResponse);
        when(campaignMapper.toEntity(campaignRequest)).thenReturn(campaign);

        CampaignResponse result = campaignService.createCampaign(campaignRequest);

        assertEquals(expectedResponse.getId(), result.getId());
        assertEquals(expectedResponse.getName(), result.getName());

        verify(campaignRepository).save(any(Campaign.class));
        verify(campaignMapper).toResponse(campaign);
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CampaignCreatedEvent.class)
        );    }

    @Test
    void createCampaign_shouldThrowExceptionWhenStartDateIsAfterEndDate(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setStartDate(LocalDate.of(2026,11,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));
        assertThrows(InvalidCampaignException.class, () -> campaignService.createCampaign(campaignRequest));
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void createCampaign_shouldThrowExceptionWhenMinAgeIsGreaterThanMaxAge(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setStartDate(LocalDate.of(2026,10,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));
        campaignRequest.setMinAge(20);
        campaignRequest.setMaxAge(18);
        assertThrows(InvalidCampaignException.class, () -> campaignService.createCampaign(campaignRequest));
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void getCampaign_shouldReturnCampaignSuccessfully(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(18);
        campaign.setMaxAge(25);
        campaign.setStartDate(LocalDate.of(2026,10,1));
        campaign.setEndDate(LocalDate.of(2026,10,30));

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test Campaign");
        expectedResponse.setDescription("Test Campaign Description");

        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(campaignMapper.toResponse(campaign)).thenReturn(expectedResponse);

        CampaignResponse result = campaignService.getCampaign(1L);

        assertEquals(expectedResponse.getId(), result.getId());
        assertEquals(expectedResponse.getName(), result.getName());

        verify(campaignRepository).findById(1L);
        verify(campaignMapper).toResponse(campaign);
        verify(campaignCacheService).getFromCache(1L);
        verify(campaignCacheService).saveToCache(1L, expectedResponse);
    }

    @Test
    void getCampaign_shouldThrowExceptionWhenCampaignNotFound(){
        when(campaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CampaignNotFoundException.class, () -> campaignService.getCampaign(999L));
    }

    @Test
    void getAllCampaigns_shouldReturnAllCampaignsSuccessfully(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Test Campaign");
        campaign.setDescription("Test Campaign Description");
        campaign.setMinAge(18);
        campaign.setMaxAge(25);
        campaign.setStartDate(LocalDate.of(2026,10,1));
        campaign.setEndDate(LocalDate.of(2026,10,30));
        List<Campaign> campaignList = new ArrayList<>();
        campaignList.add(campaign);

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Test Campaign");
        expectedResponse.setDescription("Test Campaign Description");

        when(campaignRepository.findAll()).thenReturn(campaignList);
        when(campaignMapper.toResponseList(campaignList)).thenReturn(List.of(expectedResponse));

        List<CampaignResponse> result = campaignService.getAllCampaigns();

        assertEquals(1, result.size());
        assertEquals(expectedResponse.getId(), result.getFirst().getId());
        assertEquals(expectedResponse.getName(), result.getFirst().getName());
        assertEquals(expectedResponse.getDescription(), result.getFirst().getDescription());

        verify(campaignRepository).findAll();
        verify(campaignMapper).toResponseList(campaignList);
    }

    @Test
    void updateCampaign_shouldUpdateCampaignSuccessfully(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Updated Campaign");
        campaignRequest.setDescription("Updated Campaign Description");
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(25);
        campaignRequest.setStartDate(LocalDate.of(2026,10,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));

        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Old Campaign");
        campaign.setDescription("Old Campaign Description");
        campaign.setMinAge(18);
        campaign.setMaxAge(25);
        campaign.setStartDate(LocalDate.of(2026, 9, 1));
        campaign.setEndDate(LocalDate.of(2026, 9, 30));

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Updated Campaign");
        expectedResponse.setDescription("Updated Campaign Description");

        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        when(campaignRepository.save(campaign)).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(expectedResponse);

        CampaignResponse result = campaignService.updateCampaign(1L, campaignRequest);

        assertEquals(1L, result.getId());
        assertEquals("Updated Campaign", result.getName());
        assertEquals("Updated Campaign Description", result.getDescription());

        verify(campaignRepository).findById(1L);
        verify(campaignRepository).save(campaign);
        verify(campaignMapper).toResponse(campaign);
        verify(campaignCacheService).evictCacheAfterCommit(1L);
    }

    @Test
    void updateCampaign_shouldThrowExceptionWhenCampaignNotFound(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Old Campaign");
        campaignRequest.setDescription("Old Campaign Description");
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(25);
        campaignRequest.setStartDate(LocalDate.of(2026,10,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));

        when(campaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CampaignNotFoundException.class, () -> campaignService.updateCampaign(999L, campaignRequest));
        verify(campaignRepository).findById(999L);
    }

    @Test
    void updateCampaign_shouldThrowExceptionWhenStartDateIsAfterEndDate(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Old Campaign");
        campaignRequest.setDescription("Old Campaign Description");
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(25);
        campaignRequest.setStartDate(LocalDate.of(2026,11,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));
        assertThrows(InvalidCampaignException.class, () -> campaignService.updateCampaign(1L, campaignRequest));
    }

    @Test
    void updateCampaign_shouldThrowExceptionWhenMinAgeIsGreaterThanMaxAge(){
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Old Campaign");
        campaignRequest.setDescription("Old Campaign Description");
        campaignRequest.setMinAge(25);
        campaignRequest.setMaxAge(18);
        campaignRequest.setStartDate(LocalDate.of(2026,10,1));
        campaignRequest.setEndDate(LocalDate.of(2026,10,30));
        assertThrows(InvalidCampaignException.class, () -> campaignService.updateCampaign(1L, campaignRequest));
    }

    @Test
    void deleteCampaign_shouldDeleteCampaignSuccessfully(){
        Campaign campaign = new Campaign();
        campaign.setId(1L);

        when(campaignRepository.findById(1L)).thenReturn(Optional.of(campaign));
        campaignService.deleteCampaign(1L);

        verify(campaignRepository).findById(1L);
        verify(campaignRepository).deleteById(1L);
        verify(campaignCacheService).evictCacheAfterCommit(1L);
    }

    @Test
    void deleteCampaign_shouldThrowExceptionWhenCampaignNotFound(){
        when(campaignRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(CampaignNotFoundException.class, () -> campaignService.deleteCampaign(999L));
        verify(campaignRepository).findById(999L);
    }

    @Test
    void getCampaign_shouldReturnCachedCampaign() {
        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Cached Campaign");

        when(campaignCacheService.getFromCache(1L))
                .thenReturn(expectedResponse);

        CampaignResponse result = campaignService.getCampaign(1L);

        assertEquals(expectedResponse, result);

        verify(campaignRepository, never()).findById(anyLong());
        verify(campaignCacheService, never()).saveToCache(anyLong(), any());
    }

    @Test
    void createCampaign_shouldAllowCampaignWhenMinimumAgeIsNotSpecified() {
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setStartDate(LocalDate.of(2026, 10, 1));
        campaignRequest.setEndDate(LocalDate.of(2026, 10, 30));
        campaignRequest.setMinAge(null);
        campaignRequest.setMaxAge(25);

        Campaign campaign = new Campaign();
        campaign.setId(1L);

        CampaignResponse expectedResponse = new CampaignResponse();

        when(campaignMapper.toEntity(campaignRequest)).thenReturn(campaign);
        when(campaignRepository.save(any(Campaign.class))).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(expectedResponse);

        CampaignResponse result = campaignService.createCampaign(campaignRequest);

        assertEquals(expectedResponse, result);

        verify(campaignRepository).save(any(Campaign.class));
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CampaignCreatedEvent.class)
        );
    }

    @Test
    void createCampaign_shouldAllowCampaignWhenMaximumAgeIsNotSpecified() {
        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setStartDate(LocalDate.of(2026, 10, 1));
        campaignRequest.setEndDate(LocalDate.of(2026, 10, 30));
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(null);

        Campaign campaign = new Campaign();
        campaign.setId(1L);

        CampaignResponse expectedResponse = new CampaignResponse();

        when(campaignMapper.toEntity(campaignRequest)).thenReturn(campaign);
        when(campaignRepository.save(any(Campaign.class))).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(expectedResponse);

        CampaignResponse result = campaignService.createCampaign(campaignRequest);

        assertEquals(expectedResponse, result);

        verify(campaignRepository).save(any(Campaign.class));
        verify(outboxEventService, times(1)).saveEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(CampaignCreatedEvent.class)
        );
    }

}
