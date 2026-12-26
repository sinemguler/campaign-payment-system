package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.CampaignRequest;
import com.example.campaignpaymentsystem.dto.response.CampaignResponse;
import com.example.campaignpaymentsystem.enums.CampaignStatus;
import com.example.campaignpaymentsystem.exception.CampaignNotFoundException;
import com.example.campaignpaymentsystem.service.CampaignService;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@WebMvcTest(CampaignController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CampaignControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampaignService campaignService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void reateCampaign_shouldCreateCampaignSuccessfully() throws Exception {

        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Genç Müşteri Kampanyası");
        campaignRequest.setDescription("18-30 yaş arası müşterilere özel kampanya");
        campaignRequest.setStartDate(LocalDate.of(2026, 9, 1));
        campaignRequest.setEndDate(LocalDate.of(2026, 12, 31));
        campaignRequest.setMinAge(18);
        campaignRequest.setMaxAge(30);

        CampaignResponse expectedResponse = createExpectedResponse();

        when(campaignService.createCampaign(any(CampaignRequest.class))).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/campaigns").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(campaignRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Genç Müşteri Kampanyası"))
                .andExpect(jsonPath("$.description").value("18-30 yaş arası müşterilere özel kampanya"))
                .andExpect(jsonPath("$.minAge").value(18))
                .andExpect(jsonPath("$.maxAge").value(30))
                .andExpect(jsonPath("$.campaignStatus").value("ACTIVE"));

        verify(campaignService).createCampaign(any(CampaignRequest.class));
    }

    @Test
    void getCampaign_shouldReturnCampaignSuccessfully() throws Exception {

        CampaignResponse expectedResponse = createExpectedResponse();

        when(campaignService.getCampaign(1L)).thenReturn(expectedResponse);

        mockMvc.perform(get("/api/campaigns/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Genç Müşteri Kampanyası"))
                .andExpect(jsonPath("$.description")
                        .value("18-30 yaş arası müşterilere özel kampanya"))
                .andExpect(jsonPath("$.startDate").value("2026-09-01"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.minAge").value(18))
                .andExpect(jsonPath("$.maxAge").value(30))
                .andExpect(jsonPath("$.campaignStatus").value("ACTIVE"));

        verify(campaignService).getCampaign(1L);
    }

    @Test
    void getCampaign_shouldReturnNotFoundWhenCampaignDoesNotExist() throws Exception {

        when(campaignService.getCampaign(999L)).thenThrow(new CampaignNotFoundException("Campaign not found"));

        mockMvc.perform(get("/api/campaigns/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Campaign not found"));
        verify(campaignService).getCampaign(999L);
    }

    @Test
    void getAllCampaigns_shouldReturnAllCampaignsSuccessfully() throws Exception {

        CampaignResponse campaign1 = createExpectedResponse();

        CampaignResponse campaign2 = new CampaignResponse();
        campaign2.setId(2L);
        campaign2.setName("Yaz Kampanyası");
        campaign2.setDescription("Yaz dönemine özel kampanya");
        campaign2.setStartDate(LocalDate.of(2026, 6, 1));
        campaign2.setEndDate(LocalDate.of(2026, 8, 31));
        campaign2.setMinAge(18);
        campaign2.setMaxAge(40);
        campaign2.setCampaignStatus(CampaignStatus.ACTIVE);

        when(campaignService.getAllCampaigns()).thenReturn(List.of(campaign1,campaign2));

        mockMvc.perform(get("/api/campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Genç Müşteri Kampanyası"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name")
                        .value("Yaz Kampanyası"));

        verify(campaignService).getAllCampaigns();
    }

    @Test
    void updateCampaign_shouldUpdateCampaignSuccessfully() throws Exception {

        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Güncellenmiş Kampanya");
        campaignRequest.setDescription("Güncellenmiş kampanya açıklaması");
        campaignRequest.setStartDate(LocalDate.of(2026, 10, 1));
        campaignRequest.setEndDate(LocalDate.of(2026, 12, 31));
        campaignRequest.setMinAge(20);
        campaignRequest.setMaxAge(35);

        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Güncellenmiş Kampanya");
        expectedResponse.setDescription("Güncellenmiş kampanya açıklaması");
        expectedResponse.setStartDate(LocalDate.of(2026, 10, 1));
        expectedResponse.setEndDate(LocalDate.of(2026, 12, 31));
        expectedResponse.setMinAge(20);
        expectedResponse.setMaxAge(35);
        expectedResponse.setCampaignStatus(CampaignStatus.ACTIVE);

        when(campaignService.updateCampaign(eq(1L), any(CampaignRequest.class))).thenReturn(expectedResponse);

        mockMvc.perform(put("/api/campaigns/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(campaignRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Güncellenmiş Kampanya"))
                .andExpect(jsonPath("$.description")
                        .value("Güncellenmiş kampanya açıklaması"))
                .andExpect(jsonPath("$.startDate").value("2026-10-01"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"))
                .andExpect(jsonPath("$.minAge").value(20))
                .andExpect(jsonPath("$.maxAge").value(35))
                .andExpect(jsonPath("$.campaignStatus").value("ACTIVE"));

        verify(campaignService).updateCampaign(eq(1L), any(CampaignRequest.class));
    }


    @Test
    void updateCampaign_shouldReturnNotFoundWhenCampaignDoesNotExist() throws Exception {

        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("Güncellenmiş Kampanya");
        campaignRequest.setDescription("Güncellenmiş kampanya açıklaması");
        campaignRequest.setStartDate(LocalDate.of(2026, 10, 1));
        campaignRequest.setEndDate(LocalDate.of(2026, 12, 31));
        campaignRequest.setMinAge(20);
        campaignRequest.setMaxAge(35);

        when(campaignService.updateCampaign(eq(999L), any(CampaignRequest.class))).thenThrow(new CampaignNotFoundException("Campaign not found"));

        mockMvc.perform(put("/api/campaigns/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(campaignRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Campaign not found"));

        verify(campaignService).updateCampaign(eq(999L), any(CampaignRequest.class));

    }

    @Test
    void deleteCampaign_shouldDeleteCampaignSuccessfully() throws Exception {

        doNothing().when(campaignService).deleteCampaign(1L);

        mockMvc.perform(delete("/api/campaigns/1"))
                .andExpect(status().isNoContent());

        verify(campaignService).deleteCampaign(1L);
    }


    @Test
    void deleteCampaign_shouldReturnNotFoundWhenCampaignDoesNotExist() throws Exception {

        doThrow(new CampaignNotFoundException("Campaign not found"))
                .when(campaignService)
                .deleteCampaign(999L);

        mockMvc.perform(delete("/api/campaigns/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Campaign not found"));

        verify(campaignService).deleteCampaign(999L);
    }

    @Test
    void createCampaign_shouldReturnBadRequestWhenValidationFails() throws Exception {

        CampaignRequest campaignRequest = new CampaignRequest();
        campaignRequest.setName("");
        campaignRequest.setDescription("");
        campaignRequest.setStartDate(null);
        campaignRequest.setEndDate(null);

        mockMvc.perform(post("/api/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(campaignRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.startDate").exists())
                .andExpect(jsonPath("$.errors.endDate").exists());

        verifyNoInteractions(campaignService);
    }


    private static @NonNull CampaignResponse createExpectedResponse() {
        CampaignResponse expectedResponse = new CampaignResponse();
        expectedResponse.setId(1L);
        expectedResponse.setName("Genç Müşteri Kampanyası");
        expectedResponse.setDescription("18-30 yaş arası müşterilere özel kampanya");
        expectedResponse.setStartDate(LocalDate.of(2026, 9, 1));
        expectedResponse.setEndDate(LocalDate.of(2026, 12, 31));
        expectedResponse.setMinAge(18);
        expectedResponse.setMaxAge(30);
        expectedResponse.setCampaignStatus(CampaignStatus.ACTIVE);
        return expectedResponse;
    }
}
