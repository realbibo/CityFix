package tn.esprit.cityfix.report;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.data.mongodb.auto-index-creation=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "cityfix.outbox.enabled=false"})
@AutoConfigureMockMvc
class ReportServiceApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void helloEndpointAnswers() throws Exception {
        mvc.perform(get("/api/v1/hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("report-service"));
    }
}
