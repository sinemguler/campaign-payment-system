package com.example.campaignpaymentsystem.mapper;
import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.entity.Campaign;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CampaignMapperTest {
    private CampaignMapper campaignMapper;

    @BeforeEach
    void setUp() {
        campaignMapper = new CampaignMapper();
    }

    @Test
    void toResponse_shouldMapCampaignToResponse() {
        Campaign campaign = new Campaign();
        campaign.setId(1L);
        campaign.setName("Summer Campaign");
        campaign.setDescription("Summer discount");
        campaign.setMinAge(18);
        campaign.setMaxAge(65);
        campaign.setCampaignStatus(CampaignStatus.ACTIVE);

        CampaignResponse response = campaignMapper.toResponse(campaign);

        assertEquals(1L, response.getId());
        assertEquals("Summer Campaign", response.getName());
        assertEquals("Summer discount", response.getDescription());
        assertEquals(18, response.getMinAge());
        assertEquals(65, response.getMaxAge());
        assertEquals(CampaignStatus.ACTIVE, response.getCampaignStatus());
    }

    @Test
    void toEntity_shouldMapRequestToCampaign() {
        CampaignRequest request = new CampaignRequest();
        request.setName("Summer Campaign");
        request.setDescription("Summer discount");
        request.setMinAge(18);
        request.setMaxAge(65);

        Campaign campaign = campaignMapper.toEntity(request);

        assertEquals("Summer Campaign", campaign.getName());
        assertEquals("Summer discount", campaign.getDescription());
        assertEquals(18, campaign.getMinAge());
        assertEquals(65, campaign.getMaxAge());
    }

    @Test
    void updateEntity_shouldUpdateCampaignFields() {
        Campaign campaign = new Campaign();
        campaign.setName("Old Campaign");
        campaign.setDescription("Old description");

        CampaignRequest request = new CampaignRequest();
        request.setName("New Campaign");
        request.setDescription("New description");
        request.setMinAge(18);
        request.setMaxAge(65);

        campaignMapper.updateEntity(request, campaign);

        assertEquals("New Campaign", campaign.getName());
        assertEquals("New description", campaign.getDescription());
        assertEquals(18, campaign.getMinAge());
        assertEquals(65, campaign.getMaxAge());
    }

    @Test
    void toResponseList_shouldMapCampaignList() {
        Campaign first = new Campaign();
        first.setId(1L);
        first.setName("Campaign 1");

        Campaign second = new Campaign();
        second.setId(2L);
        second.setName("Campaign 2");

        List<CampaignResponse> responses =
                campaignMapper.toResponseList(List.of(first, second));

        assertEquals(2, responses.size());
        assertEquals("Campaign 1", responses.get(0).getName());
        assertEquals("Campaign 2", responses.get(1).getName());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsEmpty() {
        List<CampaignResponse> responses =
                campaignMapper.toResponseList(List.of());

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void toResponseList_shouldReturnEmptyListWhenInputIsNull() {
        List<CampaignResponse> responses =
                campaignMapper.toResponseList(null);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }
}
