package com.fadesmo.supportdesk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class SupportdeskLiteApplicationTests {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("supportdesk.jwt.secret", () -> "test-secret-test-secret-test-secret-123456");
        registry.add("supportdesk.bootstrap.admin-email", () -> "admin@test.dev");
        registry.add("supportdesk.bootstrap.admin-password", () -> "admin12345");
        registry.add("supportdesk.bootstrap.admin-full-name", () -> "Test Admin");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void supportsCompleteTicketWorkflowWithRoleIsolation() throws Exception {
        String adminToken = login("admin@test.dev", "admin12345");

        createStaffUser(adminToken, "Nora Agent", "agent@test.dev", "agent12345", "AGENT");

        String customerToken = registerCustomer();
        Long ticketId = createTicket(customerToken);

        String agentToken = login("agent@test.dev", "agent12345");

        mockMvc.perform(patch("/api/v1/tickets/{ticketId}/claim", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/v1/tickets/{ticketId}/comments", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "body": "Payment provider timeout confirmed in logs.",
                                  "internalNote": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.comments[0].internalNote").value(true));

        mockMvc.perform(get("/api/v1/tickets/{ticketId}", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments").isEmpty());

        mockMvc.perform(patch("/api/v1/tickets/{ticketId}/status", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESOLVED",
                                  "note": "Billing page is loading after provider retry fix."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket.status").value("RESOLVED"));

        mockMvc.perform(get("/api/v1/dashboard/metrics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.ticketsByStatus.RESOLVED").value(1));
    }

    private void createStaffUser(String adminToken, String fullName, String email, String password, String role) throws Exception {
        mockMvc.perform(post("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "%s",
                                  "email": "%s",
                                  "password": "%s",
                                  "role": "%s"
                                }
                                """.formatted(fullName, email, password, role)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value(role));
    }

    private String registerCustomer() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Camille Customer",
                                  "email": "customer@test.dev",
                                  "password": "customer12345"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return json(result).at("/accessToken").asText();
    }

    private Long createTicket(String customerToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Cannot access billing page",
                                  "description": "The billing page returns a blank screen after login.",
                                  "priority": "HIGH"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticket.status").value("OPEN"))
                .andReturn();
        return json(result).at("/ticket/id").asLong();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return json(result).at("/accessToken").asText();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
