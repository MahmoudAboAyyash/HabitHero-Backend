package com.habithero.habithero;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:habithero",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class HabitheroApplicationTests {

    @LocalServerPort
    private int port;

    @Test
    void createsUpdatesAndDeletesHabit() throws Exception {
        URI endpoint = URI.create("http://localhost:" + port + "/api/habits");
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest create = HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"name":"M4-Test: Java üben","targetPerWeek":3}
                        """))
                .build();

        var created = client.send(create, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, created.statusCode());

        var listed = client.send(HttpRequest.newBuilder(endpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, listed.statusCode());
        assertTrue(listed.body().contains("M4-Test: Java üben"));

        long id = JsonMapper.builder().build().readTree(created.body()).get("id").asLong();
        var update = HttpRequest.newBuilder(URI.create(endpoint + "/" + id))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("""
                        {"name":"M4-Test: Java wiederholen","targetPerWeek":4}
                        """))
                .build();
        var updated = client.send(update, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, updated.statusCode());
        var refreshed = client.send(HttpRequest.newBuilder(endpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(refreshed.body().contains("M4-Test: Java wiederholen"));

        HttpRequest delete = HttpRequest.newBuilder(URI.create(endpoint + "/" + id))
                .header("Origin", "https://habithero-frontend.onrender.com")
                .DELETE()
                .build();
        var deleted = client.send(delete, HttpResponse.BodyHandlers.ofString());
        assertEquals(204, deleted.statusCode());
        assertEquals("https://habithero-frontend.onrender.com",
                deleted.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());

        var afterDelete = client.send(HttpRequest.newBuilder(endpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, afterDelete.statusCode());
        assertFalse(afterDelete.body().contains("M4-Test: Java wiederholen"));
    }

    @Test
    void keepsAccountHabitsPrivateAndPersistsOneCompletionPerDay() throws Exception {
        URI root = URI.create("http://localhost:" + port + "/api/");
        {
            var client = HttpClient.newHttpClient();
            String credentials = """
                    {"username":"tracking-owner","password":"tracking-test-password"}
                    """;
            var account = send(client, root, "auth/register", "POST", credentials, null);
            assertEquals(201, account.statusCode());
            var json = JsonMapper.builder().build();
            String token = json.readTree(account.body()).get("token").asText();

            var created = send(client, root, "habits", "POST",
                    """
                    {"name":"Private reading","targetPerWeek":2}
                    """, token);
            assertEquals(201, created.statusCode());
            long id = json.readTree(created.body()).get("id").asLong();
            String path = "habits/" + id;
            String today = LocalDate.now(ZoneId.of("Europe/Berlin")).toString();
            String completion = path + "/completions/" + today;

            assertFalse(send(client, root, "habits", "GET", null, null).body().contains("Private reading"));
            assertEquals(404, send(client, root, completion, "PUT", "{\"completed\":true}", null).statusCode());
            assertEquals(204, send(client, root, path, "DELETE", null, null).statusCode());

            for (int attempt = 0; attempt < 2; attempt++) {
                assertEquals(200, send(client, root, completion, "PUT", "{\"completed\":true}", token).statusCode());
            }
            var listed = json.readTree(send(client, root, "habits", "GET", null, token).body());
            assertEquals(today, listed.get(0).get("completedDates").get(0).asText());
            assertEquals(1, listed.get(0).get("completedDates").size());

            var undone = send(client, root, completion, "PUT", "{\"completed\":false}", token);
            assertEquals(200, undone.statusCode());
            assertEquals(0, json.readTree(undone.body()).get("completedDates").size());

            assertEquals(204, send(client, root, "auth/logout", "POST", null, token).statusCode());
            assertEquals(401, send(client, root, "habits", "GET", null, token).statusCode());
            assertEquals(401, send(client, root, "auth/login", "POST",
                    credentials.replace("tracking-test-password", "wrong-tracking-password"), null).statusCode());
            var login = send(client, root, "auth/login", "POST", credentials, null);
            assertEquals(200, login.statusCode());
            String newToken = json.readTree(login.body()).get("token").asText();
            assertTrue(send(client, root, "habits", "GET", null, newToken).body().contains("Private reading"));
        }
    }

    private static HttpResponse<String> send(HttpClient client, URI root, String path, String method,
            String body, String token) throws Exception {
        var request = HttpRequest.newBuilder(root.resolve(path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
