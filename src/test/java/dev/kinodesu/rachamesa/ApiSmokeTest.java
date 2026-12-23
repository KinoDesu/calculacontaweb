package dev.kinodesu.rachamesa;

import dev.kinodesu.rachamesa.infrastructure.jobs.ExpiredTableCleanupJob;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sobe a API inteira com banco em memória e percorre todas as rotas. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:smoke;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "server.servlet.context-path=/bill-calculator",
        "app.push.enabled=false",
        "app.cleanup.enabled=true",
        "app.cleanup.idle-hours=0",
        "app.cleanup.retention-hours=0",
        "app.cleanup.cron=-",
        // O teste dispara dezenas de requisições seguidas: limite alto para não interferir.
        "app.ratelimit.requests-per-second=10000",
        "app.ratelimit.burst=100000",
        "app.ratelimit.key-search-per-minute=100000",
        "app.ratelimit.key-search-burst=100000"
})
class ApiSmokeTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ExpiredTableCleanupJob cleanupJob;

    @Test
    void walksThroughEveryRoute() throws Exception {
        HttpResponse<String> created = send("POST", "/table", null, newTable("Sexta"));
        assertEquals(201, created.statusCode(), created.body());

        String key = field(created.body(), "tableKey");
        String tableId = field(created.body(), "tableId");
        String code = field(created.body(), "code");
        String clientId = field(created.body(), "creatorClientId");
        assertEquals(6, code.length());

        assertEquals(401, send("GET", "/table/" + tableId, null, null).statusCode());

        expect(200, "GET", "/table/" + tableId, key, null);
        expect(200, "GET", "/table/code/" + code, key, null);
        String state = expect(200, "GET", "/table/code/" + code + "/state", key, null);
        assertTrue(state.contains("\"table\"") && state.contains("\"clients\"") && state.contains("\"orders\""), state);
        expect(200, "GET", "/table/" + tableId + "/qrCode", key, null);
        assertTrue(expect(200, "GET", "/table/" + tableId + "/clients", key, null).contains("Bia"));
        expect(200, "GET", "/client/" + clientId, key, null);
        expect(204, "PUT", "/client/" + clientId + "/push-token", key,
                "{\"pushToken\":\"ExponentPushToken[xxxxxxxxxxxxxxxxxxxxxx]\"}");

        assertTrue(expect(200, "PUT", "/table/" + tableId + "/service", key, "{\"servicePercent\":10}")
                .contains("\"servicePercent\":10"));
        expect(400, "PUT", "/table/" + tableId + "/service", key, "{\"servicePercent\":101}");

        String order = expect(201, "POST", "/table/" + tableId + "/orders", key,
                "{\"name\":\"Pizza\",\"unitPrice\":10.00,\"quantity\":1,\"clientList\":[\"" + clientId + "\"]}");
        String orderId = field(order, "orderId");

        assertTrue(expect(200, "GET", "/table/" + tableId + "/orders", key, null).contains("Pizza"));
        expect(200, "GET", "/order/" + orderId, key, null);

        // Aumentar a mesa não zera o serviço.
        String updated = expect(201, "POST", "/table", key,
                "{\"tableId\":\"" + tableId + "\",\"tableName\":\"Sexta\",\"clientQuantity\":3,\"clientNames\":[\"Caio\"]}");
        assertTrue(updated.contains("\"servicePercent\":10"), updated);

        // Outra mesa não alcança nada desta.
        String otherKey = field(send("POST", "/table", null, newTable("Outra")).body(), "tableKey");
        expect(404, "GET", "/table/" + tableId, otherKey, null);
        expect(404, "GET", "/order/" + orderId, otherKey, null);
        expect(404, "DELETE", "/order/" + orderId, otherKey, null);
        expect(404, "GET", "/client/" + clientId, otherKey, null);

        assertTrue(field(expect(201, "POST", "/table/code/" + code + "/key", null, null), "tableKey").length() > 20);

        expect(204, "DELETE", "/order/" + orderId, key, null);
        expect(204, "DELETE", "/table/" + tableId + "/orders", key, null);

        expect(404, "GET", "/rota-que-nao-existe", key, null);
        expect(200, "GET", "/actuator/health/readiness", null, null);
        expect(200, "GET", "/v3/api-docs", null, null);

        // Exclusão de dados: some o cliente e seus vínculos.
        expect(204, "DELETE", "/client/" + clientId, key, null);
        expect(404, "GET", "/client/" + clientId, key, null);

        cleanupJob.cleanExpiredTables();
        expect(401, "GET", "/table/" + tableId, key, null);
    }

    private static String newTable(String name) {
        return "{\"tableName\":\"" + name + "\",\"clientQuantity\":2,\"clientNames\":[\"Ana\",\"Bia\"],"
                + "\"redirectUrl\":\"https://exemplo.test\"}";
    }

    private String expect(int status, String method, String path, String key, String body)
            throws IOException, InterruptedException {
        HttpResponse<String> response = send(method, path, key, body);
        assertEquals(status, response.statusCode(), method + " " + path + " -> " + response.body());
        return response.body();
    }

    private HttpResponse<String> send(String method, String path, String key, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest
                .newBuilder(URI.create("http://localhost:" + port + "/bill-calculator" + path))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));

        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        if (key != null) {
            request.header("X-Table-Key", key);
        }

        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]+)\"").matcher(json);
        assertTrue(matcher.find(), name + " ausente em " + json);
        return matcher.group(1);
    }
}
