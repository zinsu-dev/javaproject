package com.campuscourier.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.user.model.UserRole;
import com.campuscourier.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end security proof against the REAL stack (filters, services,
 * Flyway-migrated H2): registration, login, tokens, roles, ownership.
 * Each test rolls back (@Transactional); the bootstrap admin is created
 * once at context startup from the ADMIN_* test properties below.
 */
@SpringBootTest(properties = {
        "ADMIN_EMAIL=admin@test.local",
        "ADMIN_PASSWORD=adminpass123",
        // Own database: the bootstrap admin commits at startup (outside
        // test transactions), so contexts must not share one H2 instance.
        "spring.datasource.url=jdbc:h2:mem:authtestdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTest {

    private static final String DEV_SECRET =
            "dev-only-insecure-secret-change-me-please-use-at-least-32-bytes";

    @Autowired
    private MockMvc mockMvc;

    // Plain mapper: only readTree() is needed (tree model needs no modules).
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UserRepository userRepository;

    // ---------- helpers ----------

    private String register(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Test User", "email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return tokenOf(result);
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return tokenOf(result);
    }

    private String tokenOf(MvcResult result) throws Exception {
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }

    private String createParcel(String token, String sender) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/parcels")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parcelType": "DOCUMENT", "senderName": "%s",
                                 "recipientName": "Kofi", "pickupLocation": "Hall A",
                                 "destination": "Library", "weight": 1.5}
                                """.formatted(sender)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String adminToken() throws Exception {
        return login("admin@test.local", "adminpass123");
    }

    private String registerRider(String adminToken, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/riders")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Rider One", "phoneNumber": "0244000001",
                                 "email": "%s", "password": "riderpass1"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("RIDER", body.get("role").asText());
        return login(email, "riderpass1");
    }

    // ---------- registration & login ----------

    @Test
    void bootstrapAdminExistsFromEnvironment() {
        // The ApplicationRunner created this admin at startup from the
        // ADMIN_EMAIL / ADMIN_PASSWORD test properties.
        assertTrue(userRepository.findByEmail("admin@test.local").isPresent());
        assertEquals(UserRole.ADMIN,
                userRepository.findByEmail("admin@test.local").orElseThrow().getRole());
    }

    @Test
    void registerCreatesCustomerWithHashedPassword() throws Exception {
        String token = register("fresh@example.com", "password123");
        assertTrue(token != null && !token.isBlank());

        var stored = userRepository.findByEmail("fresh@example.com").orElseThrow();
        assertEquals(UserRole.CUSTOMER, stored.getRole());
        // BCrypt hash, never the plaintext.
        assertNotEquals("password123", stored.getPasswordHash());
        assertTrue(stored.getPasswordHash().startsWith("$2a$")
                || stored.getPasswordHash().startsWith("$2b$"));
    }

    @Test
    void registerIgnoresSmuggledRoleField() throws Exception {
        // Either outcome is secure: unknown-field rejection (400), or the
        // field is ignored and the account is still a plain CUSTOMER.
        var result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Sneaky", "email": "sneaky@example.com",
                                 "password": "password123", "role": "ADMIN"}"""))
                .andReturn();
        int status = result.getResponse().getStatus();
        if (status == 201) {
            assertEquals(UserRole.CUSTOMER,
                    userRepository.findByEmail("sneaky@example.com").orElseThrow().getRole());
        } else {
            assertEquals(400, status);
            assertTrue(userRepository.findByEmail("sneaky@example.com").isEmpty());
        }
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        register("dupe@example.com", "password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Dupe", "email": "dupe@example.com",
                                 "password": "password123"}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        register("login@example.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "login@example.com", "password": "wrong-password"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void meReturnsOwnProfileWithToken() throws Exception {
        String token = register("me@example.com", "password123");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void meWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        register("exp@example.com", "password123");
        var stored = userRepository.findByEmail("exp@example.com").orElseThrow();
        Date past = new Date(System.currentTimeMillis() - 60_000);
        String expired = Jwts.builder()
                .subject(stored.getId().toString())
                .claim("email", stored.getEmail())
                .claim("role", "CUSTOMER")
                .issuedAt(new Date(past.getTime() - 60_000))
                .expiration(past)
                .signWith(Keys.hmacShaKeyFor(DEV_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        String token = register("tamper@example.com", "password123");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token + "tampered"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- ownership & roles ----------

    @Test
    void customerSeesOnlyOwnParcels() throws Exception {
        String alice = register("alice@example.com", "password123");
        String bob = register("bob@example.com", "password123");
        createParcel(alice, "Alice");
        createParcel(alice, "Alice");
        createParcel(bob, "Bob");

        MvcResult result = mockMvc.perform(get("/api/parcels")
                        .header("Authorization", "Bearer " + alice))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode list = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(2, list.size());
    }

    @Test
    void customerCannotViewAnotherCustomersParcel() throws Exception {
        String alice = register("alice2@example.com", "password123");
        String bob = register("bob2@example.com", "password123");
        String parcelId = createParcel(alice, "Alice");

        // Bob guesses the UUID: 404, revealing nothing.
        mockMvc.perform(get("/api/parcels/" + parcelId)
                        .header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/parcels/track/" + trackingOf(alice, parcelId))
                        .header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminSeesAllParcels() throws Exception {
        String alice = register("alice3@example.com", "password123");
        createParcel(alice, "Alice");

        MvcResult result = mockMvc.perform(get("/api/parcels")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(
                result.getResponse().getContentAsString()).size() >= 1);
    }

    @Test
    void customerCannotAssignOrChangeStatusOrDelete() throws Exception {
        String alice = register("alice4@example.com", "password123");
        String parcelId = createParcel(alice, "Alice");

        // Assign (admin-only).
        mockMvc.perform(post("/api/parcels/" + parcelId + "/assign/00000000-0000-0000-0000-000000000000")
                        .header("Authorization", "Bearer " + alice))
                .andExpect(status().isForbidden());

        // Status change (staff-only).
        mockMvc.perform(patch("/api/parcels/" + parcelId + "/status")
                        .header("Authorization", "Bearer " + alice)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "CANCELLED"}"""))
                .andExpect(status().isForbidden());

        // Delete (admin-only).
        mockMvc.perform(delete("/api/parcels/" + parcelId)
                        .header("Authorization", "Bearer " + alice))
                .andExpect(status().isForbidden());
    }

    @Test
    void riderCannotUpdateAnotherRidersParcel() throws Exception {
        String admin = adminToken();
        String alice = register("alice5@example.com", "password123");
        String parcelId = createParcel(alice, "Alice");
        String rider1 = registerRider(admin, "rider1@example.com");
        String rider2 = registerRider(admin, "rider2@example.com");

        // Rider1's OWN profile id (deterministic — never "whichever is first").
        MvcResult me = mockMvc.perform(get("/api/riders/me")
                        .header("Authorization", "Bearer " + rider1))
                .andExpect(status().isOk())
                .andReturn();
        String profileId = objectMapper.readTree(
                me.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/parcels/" + parcelId + "/assign/" + profileId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        // Rider2 (authenticated, but not assigned) cannot touch it.
        mockMvc.perform(patch("/api/parcels/" + parcelId + "/status")
                        .header("Authorization", "Bearer " + rider2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "PICKED_UP"}"""))
                .andExpect(status().isNotFound());

        // Rider1 (assigned) can.
        mockMvc.perform(patch("/api/parcels/" + parcelId + "/status")
                        .header("Authorization", "Bearer " + rider1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "PICKED_UP"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));
    }

    @Test
    void riderSeesOwnProfileAndParcels() throws Exception {
        String admin = adminToken();
        String alice = register("alice6@example.com", "password123");
        String parcelId = createParcel(alice, "Alice");
        String rider1 = registerRider(admin, "rider6@example.com");

        MvcResult me = mockMvc.perform(get("/api/riders/me")
                        .header("Authorization", "Bearer " + rider1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rider One"))
                .andReturn();
        String profileId = objectMapper.readTree(
                me.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/parcels/" + parcelId + "/assign/" + profileId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        MvcResult parcels = mockMvc.perform(get("/api/riders/me/parcels")
                        .header("Authorization", "Bearer " + rider1))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(1, objectMapper.readTree(
                parcels.getResponse().getContentAsString()).size());
    }

    @Test
    void riderCannotUseAdminEndpoints() throws Exception {
        String admin = adminToken();
        String rider = registerRider(admin, "rider7@example.com");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + rider))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminManagesUsers() throws Exception {
        String admin = adminToken();
        register("someone@example.com", "password123");

        MvcResult result = mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(
                result.getResponse().getContentAsString()).size() >= 2);
    }

    @Test
    void unauthenticatedParcelEndpointsAreRejected() throws Exception {
        mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/parcels/track/CC-FAKE123"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private String trackingOf(String token, String parcelId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/parcels/" + parcelId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(
                result.getResponse().getContentAsString()).get("trackingId").asText();
    }
}
