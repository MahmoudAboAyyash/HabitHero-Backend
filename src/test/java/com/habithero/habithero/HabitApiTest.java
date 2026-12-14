package com.habithero.habithero;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class HabitApiTest extends ApiTestSupport {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String VALID = "{\"name\":\"Read\",\"targetPerWeek\":3}";

    private String call(int expected, String method, String path, String body, String token) throws Exception {
        var root = URI.create("http://localhost:" + port + "/api/");
        var response = send(CLIENT, root, path, method, body, token);
        assertEquals(expected, response.statusCode(), method + " " + path);
        return response.body();
    }

    private String credentials(String username, String password) {
        return JSON.writeValueAsString(java.util.Map.of("username", username, "password", password));
    }

    private String register() throws Exception {
        String body = credentials(UUID.randomUUID().toString().substring(0, 20), "test-account-only");
        return JSON.readTree(call(201, "POST", "auth/register", body, null)).get("token").asText();
    }

    private String create(String token) throws Exception {
        return "habits/" + JSON.readTree(call(201, "POST", "habits", VALID, token)).get("id").asLong();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 8, -1})
    void rejectsInvalidGoals(int goal) throws Exception {
        call(400, "POST", "habits", VALID.replace("3", String.valueOf(goal)), null);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 7})
    void acceptsBoundaryGoalsAndTrimsText(int goal) throws Exception {
        var body = JSON.writeValueAsString(java.util.Map.of(
                "name", "  Read  ", "description", " Java ", "targetPerWeek", goal));
        var result = JSON.readTree(call(201, "POST", "habits", body, null));
        assertEquals(goal, result.get("targetPerWeek").asInt());
        assertEquals("Read", result.get("name").asText());
        assertEquals("Java", result.get("description").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankNames(String name) throws Exception {
        call(400, "POST", "habits", VALID.replace("Read", name), null);
    }

    @Test
    void rejectsMissingName() throws Exception {
        call(400, "POST", "habits", "{\"targetPerWeek\":3}", null);
    }

    @Test
    void rejectsLongName() throws Exception {
        call(400, "POST", "habits", VALID.replace("Read", "x".repeat(101)), null);
    }

    @Test
    void rejectsLongDescription() throws Exception {
        String body = JSON.writeValueAsString(java.util.Map.of(
                "name", "Run", "description", "x".repeat(256), "targetPerWeek", 3));
        call(400, "POST", "habits", body, null);
    }

    @Test
    void cannotEditUnknownHabit() throws Exception {
        call(404, "PUT", "habits/999999999", VALID, null);
    }

    @Test
    void invalidEditLeavesOriginalGoalIntact() throws Exception {
        String token = register();
        call(400, "PUT", create(token), VALID.replace("3", "8"), token);
        assertEquals(3, list(token).get(0).get("targetPerWeek").asInt());
    }

    private JsonNode list(String token) throws Exception {
        return JSON.readTree(call(200, "GET", "habits", null, token));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void rejectsCheckInsOutsideToday(int offset) throws Exception {
        var date = LocalDate.now(ZoneId.of("Europe/Berlin")).plusDays(offset);
        call(400, "PUT", create(null) + "/completions/" + date, "{\"completed\":true}", null);
    }

    @Test
    void rejectsMissingCompletionFlag() throws Exception {
        var today = LocalDate.now(ZoneId.of("Europe/Berlin"));
        call(400, "PUT", create(null) + "/completions/" + today, "{}", null);
    }

    @Test
    void rejectsInvalidSession() throws Exception {
        call(401, "GET", "habits", null, "invalid");
    }

    @Test
    void rejectsShortPassword() throws Exception {
        call(400, "POST", "auth/register", credentials("reader", "short"), null);
    }

    @Test
    void rejectsInvalidUsername() throws Exception {
        call(400, "POST", "auth/register", credentials("a b", "test-account-only"), null);
    }

    @Test
    void rejectsDuplicateUsernameIgnoringCase() throws Exception {
        call(201, "POST", "auth/register", credentials("UniqueUser", "test-account-only"), null);
        call(409, "POST", "auth/register", credentials("uniqueuser", "test-account-only"), null);
    }

    @Test
    void secondAccountCannotReadEditOrDeletePrivateHabit() throws Exception {
        String owner = register();
        String other = register();
        String path = create(owner);
        assertEquals(0, list(other).size());
        call(404, "PUT", path, VALID.replace("Read", "Changed"), other);
        call(204, "DELETE", path, null, other);
        assertEquals("Read", list(owner).get(0).get("name").asText());
    }
}
