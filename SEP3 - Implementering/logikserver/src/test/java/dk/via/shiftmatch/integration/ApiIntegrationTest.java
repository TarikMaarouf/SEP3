package dk.via.shiftmatch.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.MatchingClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integration test: REST API, services, JPA and a real PostgreSQL with the schema from database/01-schema.sql.
// Only the matching server is replaced, so the test does not depend on a running C# server.
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ApiIntegrationTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17")
            .withCopyFileToContainer(MountableFile.forHostPath("../database/01-schema.sql"), "/docker-entrypoint-initdb.d/01-schema.sql");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoBean MatchingClient matching;

    OffsetDateTime base = OffsetDateTime.now().truncatedTo(ChronoUnit.DAYS).plusDays(5);

    @BeforeEach
    void allRelevant() {
        // every applicant is relevant, unless a test says otherwise
        when(matching.assessApplicants(any(), any())).thenAnswer(i -> ((List<?>) i.getArgument(1)).stream()
                .map(s -> new Assessment(1, ((dk.via.shiftmatch.entities.Substitute) s).getId(), List.of(), true, true)).toList());
        when(matching.assessShifts(any(), any())).thenAnswer(i -> ((List<?>) i.getArgument(1)).stream()
                .map(s -> new Assessment(((dk.via.shiftmatch.entities.Shift) s).getId(), 1, List.of(), true, true)).toList());
    }

    @Test
    @DisplayName("UC-1 and UC-2: create account, log in and use the token")
    void accountAndLogin() throws Exception {
        String email = unique("anna");
        post("/api/accounts", null, Map.of("name", "Anna", "email", email, "password", "Test1234", "role", "SUBSTITUTE"), 201);
        // FR-02: the same e-mail with other upper and lower case letters is rejected
        error(post("/api/accounts", null, Map.of("name", "Anna 2", "email", email.toUpperCase(), "password", "x", "role", "EMPLOYER"), 409), "EMAIL_EXISTS");
        error(post("/api/accounts", null, Map.of("name", "", "email", unique("x"), "password", "x", "role", "EMPLOYER"), 400), "MISSING_FIELD");

        error(post("/api/login", null, Map.of("email", email, "password", "forkert"), 401), "INVALID_LOGIN");
        JsonNode login = post("/api/login", null, Map.of("email", email, "password", "Test1234"), 200);
        assertThat(login.get("user").get("role").asText()).isEqualTo("SUBSTITUTE");
        get("/api/profile", login.get("token").asText(), 200);
    }

    @Test
    @DisplayName("NFR-02: no token gives NOT_LOGGED_IN, and the other role gives WRONG_ROLE")
    void accessControl() throws Exception {
        String substitute = account("SUBSTITUTE");
        mvc.perform(MockMvcRequestBuilders_get("/api/profile")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NOT_LOGGED_IN"));
        error(get("/api/shifts/own", substitute, 403), "WRONG_ROLE");
        error(get("/api/profile", "forfalsket.token", 401), "NOT_LOGGED_IN");
    }

    @Test
    @DisplayName("UC-3: competences and availability on the profile")
    void profile() throws Exception {
        String substitute = account("SUBSTITUTE");
        JsonNode added = post("/api/profile/competences", substitute, Map.of("name", " Dansk "), 201);
        assertThat(added.get("name").asText()).isEqualTo("dansk");
        error(post("/api/profile/competences", substitute, Map.of("name", "DANSK"), 409), "COMPETENCE_EXISTS");
        JsonNode range = post("/api/profile/availability", substitute, Map.of("start", base.plusHours(8).toString(), "end", base.plusHours(16).toString()), 201);
        error(post("/api/profile/availability", substitute, Map.of("start", base.plusHours(16).toString(), "end", base.plusHours(8).toString()), 400), "INVALID_TIME_RANGE");

        JsonNode profile = get("/api/profile", substitute, 200);
        assertThat(profile.get("competences")).hasSize(1);
        assertThat(profile.get("availability")).hasSize(1);

        delete("/api/profile/competences/" + added.get("id").asLong(), substitute, 204);
        delete("/api/profile/availability/" + range.get("id").asLong(), substitute, 204);
        error(delete("/api/profile/availability/" + range.get("id").asLong(), substitute, 404), "NOT_FOUND");
        profile = get("/api/profile", substitute, 200);
        assertThat(profile.get("competences")).isEmpty();
        assertThat(profile.get("availability")).isEmpty();
    }

    @Test
    @DisplayName("UC-4 to UC-9: the whole flow from shift to assignment, stored in PostgreSQL")
    void wholeFlow() throws Exception {
        String school = account("EMPLOYER");
        String otherSchool = account("EMPLOYER");
        String anna = account("SUBSTITUTE");
        String bo = account("SUBSTITUTE");

        long shiftId = createShift(school, 8, 12, "Dansk i 4.b", List.of("dansk"));
        error(post("/api/shifts", school, Map.of("start", base.minusDays(10).toString(), "end", base.minusDays(10).plusHours(2).toString(), "description", "X"), 400), "START_IN_PAST");

        JsonNode open = get("/api/shifts/open", anna, 200);
        assertThat(open.findValuesAsText("id")).contains(String.valueOf(shiftId));

        long annasApplication = post("/api/shifts/" + shiftId + "/applications", anna, Map.of(), 201).get("id").asLong();
        long bosApplication = post("/api/shifts/" + shiftId + "/applications", bo, Map.of(), 201).get("id").asLong();
        error(post("/api/shifts/" + shiftId + "/applications", anna, Map.of(), 409), "ALREADY_APPLIED");

        // DD4: another employer cannot see the applicants
        error(get("/api/shifts/" + shiftId + "/applications", otherSchool, 404), "NOT_FOUND");
        assertThat(get("/api/shifts/" + shiftId + "/applications", school, 200).get("applicants")).hasSize(2);
        assertThat(get("/api/shifts/own", school, 200).get(0).get("applicationCount").asInt()).isEqualTo(2);

        JsonNode assignment = post("/api/applications/" + annasApplication + "/approval", school, Map.of(), 200);
        assertThat(assignment.get("shiftStatus").asText()).isEqualTo("ASSIGNED");
        assertThat(assignment.get("rejectedCount").asInt()).isEqualTo(1);
        error(post("/api/applications/" + bosApplication + "/approval", school, Map.of(), 409), "APPLICATION_NOT_PENDING");

        // US-3.1 AK2: the assigned shift is no longer shown as open
        assertThat(get("/api/shifts/open", bo, 200).findValuesAsText("id")).doesNotContain(String.valueOf(shiftId));
        // US-4.3: Anna sees the approval and the upcoming shift, Bo sees the rejection
        JsonNode annasOwn = get("/api/applications/own", anna, 200);
        assertThat(annasOwn.get("applications").get(0).get("status").asText()).isEqualTo("APPROVED");
        assertThat(annasOwn.get("upcomingShifts")).hasSize(1);
        assertThat(get("/api/applications/own", bo, 200).get("applications").get(0).get("status").asText()).isEqualTo("REJECTED");

        // US-4.2: an overlapping shift is rejected, a shift starting when the assigned shift ends is accepted (D3)
        long overlapping = createShift(otherSchool, 10, 14, "Overlapper", List.of());
        long backToBack = createShift(otherSchool, 12, 15, "I forlængelse", List.of());
        error(post("/api/shifts/" + overlapping + "/applications", anna, Map.of(), 409), "OVERLAP");
        post("/api/shifts/" + backToBack + "/applications", anna, Map.of(), 201);
    }

    @Test
    @DisplayName("NFR-05: two simultaneous approvals for the same shift - exactly one succeeds")
    void simultaneousApprovals() throws Exception {
        String school = account("EMPLOYER");
        long shiftId = createShift(school, 8, 12, "Samtidighed", List.of());
        long first = post("/api/shifts/" + shiftId + "/applications", account("SUBSTITUTE"), Map.of(), 201).get("id").asLong();
        long second = post("/api/shifts/" + shiftId + "/applications", account("SUBSTITUTE"), Map.of(), 201).get("id").asLong();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> approveFirst = () -> { start.await(); return approve(school, first); };
        Callable<Integer> approveSecond = () -> { start.await(); return approve(school, second); };
        Future<Integer> a = pool.submit(approveFirst);
        Future<Integer> b = pool.submit(approveSecond);
        start.countDown();
        List<Integer> statuses = List.of(a.get(), b.get());
        pool.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        JsonNode applicants = get("/api/shifts/" + shiftId + "/applications", school, 200).get("applicants");
        assertThat(applicants.findValuesAsText("status")).containsExactlyInAnyOrder("APPROVED", "REJECTED");
    }

    @Test
    @DisplayName("FR-19 to FR-21: notifications, calendar and messages after a match, stored in PostgreSQL")
    void messagesAfterMatch() throws Exception {
        String school = account("EMPLOYER");
        String anna = account("SUBSTITUTE");
        String bo = account("SUBSTITUTE");
        long shiftId = createShift(school, 8, 12, "Musik i 3.a", List.of());
        long annasApplication = post("/api/shifts/" + shiftId + "/applications", anna, Map.of(), 201).get("id").asLong();
        post("/api/shifts/" + shiftId + "/applications", bo, Map.of(), 201);

        // the school is told about both applicants
        JsonNode schoolNotes = get("/api/notifications", school, 200);
        assertThat(schoolNotes.get("unreadCount").asInt()).isEqualTo(2);
        assertThat(schoolNotes.get("notifications").get(0).get("text").asText()).contains("har ansøgt om vagten Musik i 3.a");
        assertThat(schoolNotes.get("notifications").get(0).get("type").asText()).isEqualTo("APPLIED");

        // no messages before the shift is assigned
        error(post("/api/shifts/" + shiftId + "/messages", school, Map.of("text", "Hej"), 409), "SHIFT_NOT_ASSIGNED");

        post("/api/applications/" + annasApplication + "/approval", school, Map.of(), 200);
        assertThat(get("/api/notifications", anna, 200).get("notifications").get(0).get("text").asText()).contains("Det er et match!");
        assertThat(get("/api/notifications", bo, 200).get("notifications").get(0).get("text").asText()).contains("givet til en anden");

        // the school writes, Anna is notified and answers, Bo cannot read the messages (DD4)
        post("/api/shifts/" + shiftId + "/messages", school, Map.of("text", "Klassen øver til julekoncerten."), 201);
        assertThat(get("/api/notifications", anna, 200).get("unreadCount").asInt()).isEqualTo(2);
        JsonNode conversation = get("/api/shifts/" + shiftId + "/messages", anna, 200);
        assertThat(conversation.get("messages")).hasSize(1);
        assertThat(conversation.get("messages").get(0).get("mine").asBoolean()).isFalse();
        assertThat(get("/api/notifications", anna, 200).get("unreadCount").asInt()).isZero(); // read by opening the messages
        post("/api/shifts/" + shiftId + "/messages", anna, Map.of("text", "Super, jeg tager guitaren med."), 201);
        error(get("/api/shifts/" + shiftId + "/messages", bo, 404), "NOT_FOUND");

        // the calendar shows the assigned shift with the substitute's name and two messages
        JsonNode schoolCalendar = get("/api/calendar", school, 200);
        assertThat(schoolCalendar.get(0).get("status").asText()).isEqualTo("ASSIGNED");
        assertThat(schoolCalendar.get(0).get("substitute").asText()).startsWith("SUBSTITUTE");
        assertThat(schoolCalendar.get(0).get("messageCount").asInt()).isEqualTo(2);
        assertThat(get("/api/calendar", anna, 200).get(0).get("shiftId").asLong()).isEqualTo(shiftId);
        assertThat(get("/api/calendar", bo, 200)).isEmpty(); // Bo's application was rejected

        // the list of conversations, for both parties
        JsonNode schoolConversations = get("/api/conversations", school, 200);
        assertThat(schoolConversations).hasSize(1);
        assertThat(schoolConversations.get(0).get("lastMessage").asText()).isEqualTo("Super, jeg tager guitaren med.");
        assertThat(schoolConversations.get(0).get("unreadCount").asInt()).isEqualTo(1);
        assertThat(get("/api/conversations", anna, 200).get(0).get("lastMine").asBoolean()).isTrue();
        assertThat(get("/api/conversations", bo, 200)).isEmpty();

        post("/api/notifications/read", school, Map.of(), 204);
        assertThat(get("/api/notifications", school, 200).get("unreadCount").asInt()).isZero();
    }

    // ---------- helpers

    private int approve(String token, long applicationId) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/applications/" + applicationId + "/approval").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();
    }

    private long createShift(String token, int fromHour, int toHour, String description, List<String> competences) throws Exception {
        return post("/api/shifts", token, Map.of("start", base.plusHours(fromHour).toString(), "end", base.plusHours(toHour).toString(),
                "description", description, "requiredCompetences", competences), 201).get("id").asLong();
    }

    private String account(String role) throws Exception {
        String email = unique(role.toLowerCase());
        post("/api/accounts", null, Map.of("name", role + " " + email.substring(0, 6), "email", email, "password", "Test1234", "role", role), 201);
        return post("/api/login", null, Map.of("email", email, "password", "Test1234"), 200).get("token").asText();
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.dk";
    }

    private static org.springframework.test.web.servlet.RequestBuilder MockMvcRequestBuilders_get(String url) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url);
    }

    private JsonNode post(String url, String token, Object body, int expected) throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return read(mvc.perform(request).andExpect(status().is(expected)).andReturn());
    }

    private JsonNode get(String url, String token, int expected) throws Exception {
        return read(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url)
                .header("Authorization", "Bearer " + token)).andExpect(status().is(expected)).andReturn());
    }

    private JsonNode delete(String url, String token, int expected) throws Exception {
        return read(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(url)
                .header("Authorization", "Bearer " + token)).andExpect(status().is(expected)).andReturn());
    }

    private JsonNode read(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return body.isEmpty() ? json.createObjectNode() : json.readTree(body);
    }

    private static void error(JsonNode body, String code) {
        assertThat(body.get("code").asText()).isEqualTo(code);
        assertThat(body.get("message").asText()).isNotBlank(); // a message the web server can show (NFR-06)
    }
}
