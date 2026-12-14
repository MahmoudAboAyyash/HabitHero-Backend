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

/** Prüft über HTTP, welche Eingaben die API akzeptiert und welche Daten ein Konto ändern darf. */
class HabitApiTest extends ApiTestSupport {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String VALID = "{\"name\":\"Read\",\"targetPerWeek\":3}";

    /** Prüft den erwarteten HTTP-Status und liefert den Antworttext für weitere Prüfungen. */
    private String call(int expected, String method, String path, String body, String token) throws Exception {
        var root = URI.create("http://localhost:" + port + "/api/");
        var response = send(CLIENT, root, path, method, body, token);
        assertEquals(expected, response.statusCode(), method + " " + path);
        return response.body();
    }

    /** Erzeugt den JSON-Inhalt für Anmeldung und Registrierung. */
    private String credentials(String username, String password) {
        return JSON.writeValueAsString(java.util.Map.of("username", username, "password", password));
    }

    /** Legt ein eigenes Testkonto an und liefert dessen Sitzungstoken. */
    private String register() throws Exception {
        String body = credentials(UUID.randomUUID().toString().substring(0, 20), "test-account-only");
        return JSON.readTree(call(201, "POST", "auth/register", body, null)).get("token").asText();
    }

    /** Erstellt eine Gewohnheit und gibt den Pfad mit der vom Server vergebenen ID zurück. */
    private String create(String token) throws Exception {
        return "habits/" + JSON.readTree(call(201, "POST", "habits", VALID, token)).get("id").asLong();
    }

    /** Die API muss 0, negative Werte und mehr als sieben Tage pro Woche ablehnen (HTTP 400). */
    @ParameterizedTest
    @ValueSource(ints = {0, 8, -1})
    void rejectsInvalidGoals(int goal) throws Exception {
        call(400, "POST", "habits", VALID.replace("3", String.valueOf(goal)), null);
    }

    /** An beiden erlaubten Grenzen (1 und 7) muss die API das Ziel übernehmen und Randabstände entfernen. */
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

    /** Ein leerer Name und ein Name aus Leerzeichen sind beide ungültig (HTTP 400). */
    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankNames(String name) throws Exception {
        call(400, "POST", "habits", VALID.replace("Read", name), null);
    }

    /** Fehlt das Feld für den Namen ganz, muss die API HTTP 400 zurückgeben. */
    @Test
    void rejectsMissingName() throws Exception {
        call(400, "POST", "habits", "{\"targetPerWeek\":3}", null);
    }

    /** 101 Zeichen überschreiten die erlaubte Namenslänge um ein Zeichen (HTTP 400). */
    @Test
    void rejectsLongName() throws Exception {
        call(400, "POST", "habits", VALID.replace("Read", "x".repeat(101)), null);
    }

    /** Bei 256 Zeichen überschreitet die Beschreibung die Obergrenze von 255 (HTTP 400). */
    @Test
    void rejectsLongDescription() throws Exception {
        String body = JSON.writeValueAsString(java.util.Map.of(
                "name", "Run", "description", "x".repeat(256), "targetPerWeek", 3));
        call(400, "POST", "habits", body, null);
    }

    /** Die Bearbeitung einer unbekannten ID muss mit HTTP 404 scheitern. */
    @Test
    void cannotEditUnknownHabit() throws Exception {
        call(404, "PUT", "habits/999999999", VALID, null);
    }

    /** Nach einer abgelehnten Änderung muss ein erneuter Abruf weiterhin drei Tage ergeben. */
    @Test
    void invalidEditLeavesOriginalGoalIntact() throws Exception {
        String token = register();
        call(400, "PUT", create(token), VALID.replace("3", "8"), token);
        assertEquals(3, list(token).get(0).get("targetPerWeek").asInt());
    }

    /** Lädt die gespeicherte Liste des Kontos unabhängig von der Antwort auf die letzte Änderung. */
    private JsonNode list(String token) throws Exception {
        return JSON.readTree(call(200, "GET", "habits", null, token));
    }

    /** Maßgeblich ist das Berliner Datum. Gestern und morgen sind für Check-ins gesperrt (HTTP 400). */
    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void rejectsCheckInsOutsideToday(int offset) throws Exception {
        var date = LocalDate.now(ZoneId.of("Europe/Berlin")).plusDays(offset);
        call(400, "PUT", create(null) + "/completions/" + date, "{\"completed\":true}", null);
    }

    /** Ohne Angabe des neuen Status muss die API den Check-in ablehnen (HTTP 400). */
    @Test
    void rejectsMissingCompletionFlag() throws Exception {
        var today = LocalDate.now(ZoneId.of("Europe/Berlin"));
        call(400, "PUT", create(null) + "/completions/" + today, "{}", null);
    }

    /** Ein ungültiger Token muss zu HTTP 401 führen. Die API darf nicht auf die Demo ausweichen. */
    @Test
    void rejectsInvalidSession() throws Exception {
        call(401, "GET", "habits", null, "invalid");
    }

    /** Bei weniger als zwölf Zeichen im Passwort muss die Registrierung scheitern (HTTP 400). */
    @Test
    void rejectsShortPassword() throws Exception {
        call(400, "POST", "auth/register", credentials("reader", "short"), null);
    }

    /** Leerzeichen im Benutzernamen verhindern die Registrierung (HTTP 400). */
    @Test
    void rejectsInvalidUsername() throws Exception {
        call(400, "POST", "auth/register", credentials("a b", "test-account-only"), null);
    }

    /** Die Registrierung erkennt bereits vergebene Namen unabhängig von Groß- und Kleinschreibung (HTTP 409). */
    @Test
    void rejectsDuplicateUsernameIgnoringCase() throws Exception {
        call(201, "POST", "auth/register", credentials("UniqueUser", "test-account-only"), null);
        call(409, "POST", "auth/register", credentials("uniqueuser", "test-account-only"), null);
    }

    /** Ein zweites Konto darf den privaten Eintrag weder sehen noch verändern oder löschen. */
    @Test
    void secondAccountCannotReadEditOrDeletePrivateHabit() throws Exception {
        // Arrange – Nur das erste Konto legt eine Gewohnheit an.
        String owner = register();
        String other = register();
        String path = create(owner);
        // Assert – Die Liste des zweiten Kontos muss leer sein.
        assertEquals(0, list(other).size());
        // Act – Das zweite Konto versucht, die bekannte ID direkt anzusprechen.
        call(404, "PUT", path, VALID.replace("Read", "Changed"), other);
        call(204, "DELETE", path, null, other);
        // Assert – Auch nach HTTP 204 muss der ursprüngliche Eintrag noch existieren.
        assertEquals("Read", list(owner).get(0).get("name").asText());
    }
}
