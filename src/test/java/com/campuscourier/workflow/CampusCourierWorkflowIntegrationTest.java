package com.campuscourier.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * The complete campus-courier story in ONE test, against the REAL stack
 * (filters, services, Flyway-migrated H2): register → price → create →
 * dispatch → deliver → track → rider freed. If any layer (security,
 * ownership, transitions, pricing) disagrees with another, this fails.
 */
@SpringBootTest(properties = {
        "ADMIN_EMAIL=workflow-admin@test.local",
        "ADMIN_PASSWORD=adminpass123",
        // Own database: the bootstrap admin commits at startup (outside
        // test transactions), so contexts must not share one H2 instance.
        "spring.datasource.url=jdbc:h2:mem:workflowdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@Transactional
class CampusCourierWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper json = new ObjectMapper();

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    private String tokenOf(MvcResult result) throws Exception {
        return json.readTree(body(result)).get("accessToken").asText();
    }

    private String idOf(MvcResult result) throws Exception {
        return json.readTree(body(result)).get("id").asText();
    }

    @Test
    void completeDeliveryWorkflow() throws Exception {
        // 1. Register a customer.
        MvcResult registered = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Ama Serwaa", "email": "ama@workflow.local",
                                 "password": "password123"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();

        // 2. Authenticate the customer.
        String customerToken = tokenOf(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "ama@workflow.local", "password": "password123"}"""))
                .andExpect(status().isOk())
                .andReturn());
        String auth = "Bearer " + customerToken;

        // 3. Calculate delivery pricing (BULK example, express).
        //    Parcel must exist first, so create a throwaway quote target below;
        //    here we verify the rates endpoint the UI would show first.
        mockMvc.perform(get("/api/pricing/rates")
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightRatePerKg").value(200))
                .andExpect(jsonPath("$.distanceRatePerKm").value(100));

        // 4. Create a parcel.
        MvcResult created = mockMvc.perform(post("/api/parcels")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parcelType": "BULK", "senderName": "Dept",
                                 "recipientName": "Store", "pickupLocation": "Gate",
                                 "destination": "Faculty", "weight": 2.5}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String parcelId = idOf(created);
        String trackingId = json.readTree(body(created)).get("trackingId").asText();

        // 3 (continued). Price THAT parcel: 3000 + 2.5*200 + 8*100 = 4300,
        // express 25% = 1075 → 5375.
        mockMvc.perform(post("/api/pricing/calculate")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parcelId": "%s", "distanceInKm": 8.0, "express": true}
                                """.formatted(parcelId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handlingFee").value(3000.00))
                .andExpect(jsonPath("$.weightCharge").value(500.00))
                .andExpect(jsonPath("$.distanceCharge").value(800.00))
                .andExpect(jsonPath("$.expressSurcharge").value(1075.00))
                .andExpect(jsonPath("$.totalFee").value(5375.00))
                .andExpect(jsonPath("$.currency").value("NGN"));

        // 5. Authenticate as administrator (bootstrapped from test properties).
        String adminToken = tokenOf(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "workflow-admin@test.local",
                                 "password": "adminpass123"}"""))
                .andExpect(status().isOk())
                .andReturn());
        String adminAuth = "Bearer " + adminToken;

        // 6. Register a rider (linked profile + login, atomically).
        MvcResult riderAccount = mockMvc.perform(post("/api/admin/riders")
                        .header("Authorization", adminAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Yaw Mensah", "phoneNumber": "0244123456",
                                 "email": "yaw@workflow.local", "password": "riderpass123"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("RIDER"))
                .andReturn();
        assertTrue(userRepository.findByEmail("yaw@workflow.local").isPresent());

        // 7. Assign the rider to the parcel (find their profile via /me).
        String riderToken = tokenOf(mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "yaw@workflow.local",
                                 "password": "riderpass123"}"""))
                .andExpect(status().isOk())
                .andReturn());
        String riderAuth = "Bearer " + riderToken;
        MvcResult me = mockMvc.perform(get("/api/riders/me")
                        .header("Authorization", riderAuth))
                .andExpect(status().isOk())
                .andReturn();
        String profileId = json.readTree(body(me)).get("id").asText();
        mockMvc.perform(post("/api/parcels/" + parcelId + "/assign/" + profileId)
                        .header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        // 8-11. Rider delivers: PICKED_UP → IN_TRANSIT → DELIVERED.
        for (String next : new String[]{"PICKED_UP", "IN_TRANSIT", "DELIVERED"}) {
            mockMvc.perform(patch("/api/parcels/" + parcelId + "/status")
                            .header("Authorization", riderAuth)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\": \"%s\"}".formatted(next)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(next));
        }

        // 12-13. Customer retrieves the parcel and its complete history.
        MvcResult tracked = mockMvc.perform(get("/api/parcels/track/" + trackingId)
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parcel.status").value("DELIVERED"))
                .andExpect(jsonPath("$.rider.fullName").value("Yaw Mensah"))
                .andReturn();
        JsonNode trail = json.readTree(body(tracked)).get("history");
        assertEquals(5, trail.size());
        assertEquals("PENDING", trail.get(0).get("status").asText());
        assertEquals("ASSIGNED", trail.get(1).get("status").asText());
        assertEquals("PICKED_UP", trail.get(2).get("status").asText());
        assertEquals("IN_TRANSIT", trail.get(3).get("status").asText());
        assertEquals("DELIVERED", trail.get(4).get("status").asText());

        // 14. Rider is available again (no other active parcel).
        MvcResult available = mockMvc.perform(get("/api/riders/available")
                        .header("Authorization", adminAuth))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(json.readTree(body(available)).size() >= 1);
    }
}
