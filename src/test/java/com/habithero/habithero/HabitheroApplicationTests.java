package com.habithero.habithero;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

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
}
