package com.habithero.habithero;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Startet Spring Boot auf einem freien Port. H2 hält die Testdaten im Speicher und ersetzt die produktive Datenbank. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:habithero",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
abstract class ApiTestSupport {

    @LocalServerPort
    protected int port;

    /** Sendet die Anfrage mit optionalem JSON-Inhalt. Ohne Token greift der Test auf die öffentliche Demo zu. */
    protected static HttpResponse<String> send(HttpClient client, URI root, String path, String method,
            String body, String token) throws Exception {
        var request = HttpRequest.newBuilder(root.resolve(path));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
