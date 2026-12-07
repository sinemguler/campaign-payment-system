package com.example.campaignpaymentsystem.config;
import com.example.campaignpaymentsystem.controller.CustomerController;
import com.example.campaignpaymentsystem.controller.DltReplayController;
import com.example.campaignpaymentsystem.service.CustomerService;
import com.example.campaignpaymentsystem.service.DltReplayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {DltReplayController.class, CustomerController.class})
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "app.security.admin.username=admin",
        "app.security.admin.password=admin123",
        "app.security.user.username=user",
        "app.security.user.password=user123"
})
public class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DltReplayService dltReplayService;

    @MockitoBean
    private CustomerService customerService;

    private final String validReplayJson = """
            {
                "dltTopic": "payment-created-topic-dlt",
                "partition": 0,
                "offset": 10
            }
            """;

    @Test
    void adminEndpoint_withoutAuth_shouldReturn401() throws Exception {
        mockMvc.perform(post("/api/admin/dlt/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validReplayJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void adminEndpoint_withUserRole_shouldReturn403() throws Exception {
        mockMvc.perform(post("/api/admin/dlt/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validReplayJson))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminEndpoint_withAdminRole_shouldReturn200() throws Exception {
        mockMvc.perform(post("/api/admin/dlt/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validReplayJson))
                .andExpect(status().isOk());
    }

    @Test
    void publicEndpoint_withoutAuth_shouldBePermitted() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk());
    }
}
