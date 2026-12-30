package tn.esprit.cityfix.intervention;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class ReportClientFallbackTest {

    static HttpServer gateway;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) throws Exception {
        gateway = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        gateway.createContext("/api/reports/", exchange -> {
            try (exchange) {
                if (!"Bearer test".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(401, -1);
                } else if (exchange.getRequestURI().getPath().equals("/api/reports/r2")) {
                    byte[] body = """
                            {"id":"r2","title":"test","status":"OPEN"}
                            """.getBytes();
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                } else {
                    exchange.sendResponseHeaders(503, -1);
                }
            }
        });
        gateway.start();
        properties.add("GATEWAY_URL", () -> "http://127.0.0.1:" + gateway.getAddress().getPort());
    }

    @AfterAll
    static void stopGateway() {
        gateway.stop(0);
    }

    @Test
    void forwardsBearerToGateway() throws Exception {
        mvc.perform(get("/api/interventions/plan/r2").header("Authorization", "Bearer test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value("r2"));
    }

    @Autowired
    MockMvc mvc;

    @Test
    void reportServiceDownGivesFallback503() throws Exception {
        mvc.perform(get("/api/interventions/plan/r1").header("Authorization", "Bearer test"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Fallback du circuit breaker"));
    }
}
