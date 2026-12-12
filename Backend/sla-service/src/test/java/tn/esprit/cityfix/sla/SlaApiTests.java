package tn.esprit.cityfix.sla;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.sla.client.DepartmentClient;
import tn.esprit.cityfix.sla.client.DepartmentDto;
import tn.esprit.cityfix.sla.client.DepartmentUnavailableException;
import tn.esprit.cityfix.sla.messaging.Events;
import tn.esprit.cityfix.sla.messaging.SlaEventPublisher;
import tn.esprit.cityfix.sla.repository.SlaTrackerRepository;
import tn.esprit.cityfix.sla.service.SlaTrackerService;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de bout en bout du service (H2, sans RabbitMQ ni Eureka).
 * department-service et la publication RabbitMQ sont simulés ; l'horloge est contrôlée.
 * Chaque test est annulé à la fin (@Transactional) : les tests ne se gênent pas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SlaApiTests {

    static final Instant T0 = Instant.parse("2026-12-01T08:00:00Z");

    @TestConfiguration
    static class TestClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(T0);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;
    @Autowired SlaTrackerService trackerService;
    @Autowired SlaTrackerRepository trackerRepository;

    @MockitoBean DepartmentClient departmentClient;
    @MockitoBean SlaEventPublisher publisher;

    @BeforeEach
    void setUp() {
        clock.set(T0);
        when(departmentClient.getDepartment(anyString()))
                .thenAnswer(inv -> new DepartmentDto(1L, inv.getArgument(0), "Département",
                        inv.getArgument(0, String.class).toLowerCase() + "@cityfix.tn", "71000000"));
    }

    private String startTracker(String reportId, String category, String priority) throws Exception {
        return mvc.perform(post("/api/sla/trackers").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reportId":"%s","category":"%s","priority":"%s"}""".formatted(reportId, category, priority)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    // ------------------------------------------------------------------ politiques

    @Test
    void the_20_policies_are_seeded() throws Exception {
        mvc.perform(get("/api/sla/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(20));
        mvc.perform(get("/api/sla/policies").param("category", "roads"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].priority").value("CRITICAL"))
                .andExpect(jsonPath("$[0].maxDelayHours").value(4));
    }

    @Test
    void updating_a_policy_validates_its_input() throws Exception {
        mvc.perform(patch("/api/sla/policies/ROADS").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"LOW\",\"maxDelayHours\":200}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxDelayHours").value(200));
        mvc.perform(patch("/api/sla/policies/ROADS").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"CRITICAL\",\"maxDelayHours\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.maxDelayHours").exists());
        mvc.perform(patch("/api/sla/policies/SPACE").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"CRITICAL\",\"maxDelayHours\":5}"))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ suivis

    @Test
    void starting_a_tracker_computes_the_deadline_from_the_policy() throws Exception {
        mvc.perform(post("/api/sla/trackers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportId\":\"r-start\",\"category\":\"ROADS\",\"priority\":\"CRITICAL\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/sla/trackers/r-start")))
                .andExpect(jsonPath("$.status").value("ON_TRACK"))
                .andExpect(jsonPath("$.departmentCode").value("ROADS"))
                .andExpect(jsonPath("$.deadline").value("2026-12-01T12:00:00Z"))
                .andExpect(jsonPath("$.warningAt").value("2026-12-01T11:00:00Z"))
                .andExpect(jsonPath("$.remainingMinutes").value(240));

        // Déjà suivi → 409 ; catégorie inconnue → 400 ; signalement sans suivi → 404.
        mvc.perform(post("/api/sla/trackers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportId\":\"r-start\",\"category\":\"ROADS\",\"priority\":\"LOW\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/sla/trackers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportId\":\"r-bad\",\"category\":\"SPACE\",\"priority\":\"LOW\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.category").exists());
        mvc.perform(get("/api/sla/trackers/r-unknown"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void a_late_report_goes_at_risk_then_breached_then_to_the_admin() throws Exception {
        startTracker("r-late", "ROADS", "CRITICAL"); // 4 h, alerte à 3 h

        clock.advance(Duration.ofMinutes(185)); // 3 h 05
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.atRisk").value(1));
        mvc.perform(get("/api/sla/trackers/r-late")).andExpect(jsonPath("$.status").value("AT_RISK"));
        mvc.perform(get("/api/alerts").param("recipientId", "department:ROADS"))
                .andExpect(jsonPath("$[0].type").value("SLA_AT_RISK"));

        clock.advance(Duration.ofMinutes(60)); // 4 h 05 : échéance dépassée
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.breached").value(1));
        mvc.perform(get("/api/sla/trackers/r-late"))
                .andExpect(jsonPath("$.status").value("BREACHED"))
                .andExpect(jsonPath("$.escalationLevel").value(1))
                .andExpect(jsonPath("$.escalationPending").value(false))
                .andExpect(jsonPath("$.remainingMinutes").value(-5));
        verify(departmentClient).getDepartment("ROADS");
        verify(publisher).slaBreached(new Events.SlaBreached("r-late", "ROADS", 1));
        mvc.perform(get("/api/alerts").param("recipientId", "roads@cityfix.tn"))
                .andExpect(jsonPath("$[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$[0].type").value("SLA_BREACHED"));
        mvc.perform(get("/api/sla/breaches").param("dept", "ROADS"))
                .andExpect(jsonPath("$[0].reportId").value("r-late"));

        clock.advance(Duration.ofHours(24)); // toujours en retard 24 h après → administrateur
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.escalatedToAdmin").value(1));
        mvc.perform(get("/api/sla/trackers/r-late")).andExpect(jsonPath("$.escalationLevel").value(2));
        verify(publisher).slaBreached(new Events.SlaBreached("r-late", "ROADS", 2));
        mvc.perform(get("/api/alerts").param("recipientId", "admin"))
                .andExpect(jsonPath("$[0].type").value("SLA_ESCALATED"));

        // Réparé en retard : le suivi est clos mais reste BREACHED.
        trackerService.onInterventionCompleted("r-late", clock.instant());
        mvc.perform(get("/api/sla/trackers/r-late"))
                .andExpect(jsonPath("$.status").value("BREACHED"))
                .andExpect(jsonPath("$.resolvedAt").exists());
    }

    @Test
    void escalation_waits_and_is_retried_when_the_department_service_is_down() throws Exception {
        when(departmentClient.getDepartment("WATER")).thenThrow(new DepartmentUnavailableException("WATER"));
        startTracker("r-down", "WATER", "CRITICAL"); // 2 h

        clock.advance(Duration.ofMinutes(121));
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.breached").value(1));
        mvc.perform(get("/api/sla/trackers/r-down"))
                .andExpect(jsonPath("$.status").value("BREACHED"))
                .andExpect(jsonPath("$.escalationPending").value(true));
        mvc.perform(get("/api/alerts").param("recipientId", "admin"))
                .andExpect(jsonPath("$[0].type").value("ESCALATION_PENDING"));

        // Le service Département revient : l'escalade est relancée au contrôle suivant.
        doReturn(new DepartmentDto(4L, "WATER", "Eau", "eau@cityfix.tn", null))
                .when(departmentClient).getDepartment("WATER");
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.retried").value(1));
        mvc.perform(get("/api/sla/trackers/r-down")).andExpect(jsonPath("$.escalationPending").value(false));
        mvc.perform(get("/api/alerts").param("recipientId", "eau@cityfix.tn"))
                .andExpect(jsonPath("$[0].channel").value("EMAIL"));
    }

    @Test
    void a_manual_escalation_during_an_outage_is_retried_before_the_deadline() throws Exception {
        when(departmentClient.getDepartment("GREEN")).thenThrow(new DepartmentUnavailableException("GREEN"));
        Integer id = JsonPath.read(startTracker("r-manual", "GREEN", "LOW"), "$.id"); // 336 h : encore ON_TRACK

        mvc.perform(patch("/api/sla/trackers/{id}/escalate", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_TRACK"))
                .andExpect(jsonPath("$.escalationPending").value(true));

        doReturn(new DepartmentDto(5L, "GREEN", "Espaces verts", "verts@cityfix.tn", null))
                .when(departmentClient).getDepartment("GREEN");
        mvc.perform(post("/api/sla/check")).andExpect(jsonPath("$.retried").value(1));
        mvc.perform(get("/api/sla/trackers/r-manual")).andExpect(jsonPath("$.escalationPending").value(false));
    }

    @Test
    void a_report_repaired_in_time_is_met_and_cannot_be_escalated() throws Exception {
        String body = startTracker("r-met", "LIGHTING", "HIGH"); // 48 h
        Integer id = JsonPath.read(body, "$.id");

        trackerService.onInterventionStatusChanged("r-met", "IN_PROGRESS");
        trackerService.onInterventionCompleted("r-met", T0.plus(Duration.ofHours(10)));
        mvc.perform(get("/api/sla/trackers/r-met"))
                .andExpect(jsonPath("$.status").value("MET"))
                .andExpect(jsonPath("$.lastInterventionStatus").value("IN_PROGRESS"));

        mvc.perform(patch("/api/sla/trackers/{id}/escalate", id)).andExpect(status().isConflict());
        mvc.perform(patch("/api/sla/trackers/{id}/escalate", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void report_classified_is_idempotent_and_a_reclassification_moves_the_deadline() throws Exception {
        trackerService.onReportClassified("r-dup", "roads", "HIGH", "ROADS");
        trackerService.onReportClassified("r-dup", "roads", "HIGH", "ROADS"); // doublon de l'événement
        assertThat(trackerRepository.findAll().stream().filter(t -> t.getReportId().equals("r-dup"))).hasSize(1);
        mvc.perform(get("/api/sla/trackers/r-dup")).andExpect(jsonPath("$.deadline").value("2026-12-02T08:00:00Z"));

        trackerService.onReportClassified("r-dup", "ROADS", "CRITICAL", "ROADS"); // revue manuelle de l'IA
        mvc.perform(get("/api/sla/trackers/r-dup"))
                .andExpect(jsonPath("$.priority").value("CRITICAL"))
                .andExpect(jsonPath("$.deadline").value("2026-12-01T12:00:00Z"));
    }

    // ------------------------------------------------------------------ alertes

    @Test
    void my_alerts_need_the_user_header_from_the_gateway() throws Exception {
        mvc.perform(get("/api/alerts/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/alerts/me").header("X-User-Id", "user-42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/alerts")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/alerts/{id}/read", 999_999)).andExpect(status().isNotFound());
    }
}
