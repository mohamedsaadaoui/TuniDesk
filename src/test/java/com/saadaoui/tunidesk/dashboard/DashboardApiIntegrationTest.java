package com.saadaoui.tunidesk.dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saadaoui.tunidesk.category.repository.CategoryRepository;
import com.saadaoui.tunidesk.entity.TicketCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    private String categoryId;

    @BeforeEach
    void setUp() {

        TicketCategory category = categoryRepository.findAll().stream()
                .filter(c -> c.getName().equals("Software"))
                .findFirst()
                .orElseThrow();

        categoryId = category.getId().toString();
    }

    @Test
    void userDashboardIncludesOnlyOwnTickets() throws Exception {

        String email = "dash-" + System.nanoTime() + "@test.com";
        String userToken = register(email);

        createTicket(userToken, "User dashboard ticket 1", "LOW");
        createTicket(userToken, "User dashboard ticket 2", "HIGH");

        String adminToken = login("admin@tunidesk.com", "Admin@123");
        createTicket(adminToken, "Admin dashboard ticket", "LOW");

        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode summary = objectMapper.readTree(result.getResponse().getContentAsString());

        assertThat(summary.get("totalTickets").asLong()).isEqualTo(2);
        assertThat(summary.get("openTickets").asLong()).isEqualTo(2);
        assertThat(summary.get("unassignedTickets").asLong()).isEqualTo(2);

        JsonNode recentTickets = summary.get("recentTickets");
        assertThat(recentTickets.size()).isEqualTo(2);
        recentTickets.forEach(ticket ->
                assertThat(ticket.get("createdByEmail").asText()).isEqualTo(email));
    }

    private String register(String email) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Dashboard",
                                "lastName", "Tester",
                                "email", email,
                                "password", "Passw0rd!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private void createTicket(String token, String title, String priority) throws Exception {

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","description":"Dashboard integration test","priority":"%s","categoryId":"%s"}
                                """.formatted(title, priority, categoryId)))
                .andExpect(status().isCreated());
    }

    private String login(String email, String password) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}
