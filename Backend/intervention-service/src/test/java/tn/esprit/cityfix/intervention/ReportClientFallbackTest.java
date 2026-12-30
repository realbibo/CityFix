package tn.esprit.cityfix.intervention;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** report-service pointe vers un port fermé : le circuit breaker doit renvoyer le fallback (503). */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.client.simple.instances.report-service[0].uri=http://localhost:1"})
@AutoConfigureMockMvc
class ReportClientFallbackTest {

    @Autowired
    MockMvc mvc;

    @Test
    void reportServiceDownGivesFallback503() throws Exception {
        mvc.perform(get("/api/interventions/plan/r1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Fallback du circuit breaker"));
    }
}
