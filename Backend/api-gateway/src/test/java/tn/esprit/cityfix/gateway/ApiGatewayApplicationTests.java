package tn.esprit.cityfix.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Aucun service n'est enregistré : la Gateway doit répondre avec son fallback 503, pas une erreur brute. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@AutoConfigureWebTestClient
class ApiGatewayApplicationTests {

    @Autowired
    WebTestClient client;

    @Test
    void unknownServiceGivesFallback503() {
        client.get().uri("/api/reports/123").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.title").isEqualTo("Service indisponible (fallback de la Gateway)");
    }

    @Test
    void routesAreLoaded() {
        client.get().uri("/actuator/gateway/routes").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$[?(@.route_id=='report-service')]").exists();
    }
}
