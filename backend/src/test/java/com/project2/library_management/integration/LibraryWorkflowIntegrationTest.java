package com.project2.library_management.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LibraryWorkflowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setupMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void registerAlwaysForcesUserRole_evenIfAdminIsSent() throws Exception {
        String payload = """
                {
                  "username": "attacker01",
                  "password": "Password123",
                  "fullName": "Attacker Test",
                  "email": "attacker01@test.local",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void endToEnd_borrowApproveRenewReturn_and_fifoReservationFlow() throws Exception {
        // 1. Register two clean readers
        String reader1Token = registerAndGetToken("readerflow1", "readerflow1@test.local");
        String reader2Token = registerAndGetToken("readerflow2", "readerflow2@test.local");
        String librarianToken = loginAndGetToken("librarian", "Librarian@123");

        // 2. Reader1 attempts to reserve an available book (#4 Effective Java) -> should fail (must borrow directly)
        mockMvc.perform(post("/reservations")
                        .header("Authorization", "Bearer " + reader1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\": 4}"))
                .andExpect(status().isBadRequest());

        // 3. Reader2 reserves out-of-stock book (#7) -> WAITING at queuePosition 1
        MvcResult reserveRes = mockMvc.perform(post("/reservations")
                        .header("Authorization", "Bearer " + reader2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\": 7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.queuePosition").value(1))
                .andReturn();
        assertNotNull(reserveRes);

        // 4. Reader1 requests to borrow book #4 -> PENDING
        MvcResult reqResult = mockMvc.perform(post("/borrow-records/request")
                        .header("Authorization", "Bearer " + reader1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\": 4, \"notes\": \"Muon doc on tap\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long borrowId = objectMapper.readTree(reqResult.getResponse().getContentAsString()).get("id").asLong();

        // 5. Reader1 cannot approve their own request -> 403 Forbidden
        mockMvc.perform(put("/borrow-records/" + borrowId + "/approve")
                        .header("Authorization", "Bearer " + reader1Token))
                .andExpect(status().isForbidden());

        // 6. Librarian approves request -> BORROWED
        mockMvc.perform(put("/borrow-records/" + borrowId + "/approve")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BORROWED"))
                .andExpect(jsonPath("$.approvedBy").value("librarian"));

        // 7. Reader1 renews borrow -> renewalCount = 1
        mockMvc.perform(put("/borrow-records/" + borrowId + "/renew")
                        .header("Authorization", "Bearer " + reader1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renewalCount").value(1));

        // 8. Librarian confirms return -> RETURNED
        mockMvc.perform(put("/borrow-records/" + borrowId + "/return")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.returnedBy").value("librarian"));

        // 9. Paged dynamic search works with combined filters
        mockMvc.perform(get("/books/paged")
                        .param("keyword", "Effective")
                        .param("availableOnly", "true")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].title", containsString("Effective Java")));

        // 10. Reader1 received structured notifications (approved + returned)
        mockMvc.perform(get("/notifications/my")
                        .header("Authorization", "Bearer " + reader1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void rbacMatrix_restrictsLibrarianFromAdminOnlyActions_whileAllowingReadersLookup() throws Exception {
        String librarianToken = loginAndGetToken("librarian", "Librarian@123");

        // Librarian can list readers (USER role only) for counter checkout
        mockMvc.perform(get("/users/readers")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Librarian cannot access full user management
        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());

        // Librarian cannot delete books or waive fines
        mockMvc.perform(delete("/books/4")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/fines/1/waive")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());
    }

    private String registerAndGetToken(String username, String email) throws Exception {
        String body = String.format(
                "{\"username\":\"%s\",\"password\":\"Password123\",\"fullName\":\"%s\",\"email\":\"%s\"}",
                username, username, email
        );
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
