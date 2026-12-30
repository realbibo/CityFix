package tn.esprit.cityfix.department;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.cityfix.department.messaging.InterventionStatusChangedEvent;
import tn.esprit.cityfix.department.service.AgentService;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class DepartmentApiTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    AgentService agentService;

    @Test
    void seedsTheFiveDepartments() throws Exception {
        mvc.perform(get("/api/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].code").value("ROADS"));
        mvc.perform(get("/api/departments/lighting")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("LIGHTING"));
        mvc.perform(get("/api/departments/UNKNOWN")).andExpect(status().isNotFound());
    }

    @Test
    void createDepartmentValidatesAndRejectsDuplicates() throws Exception {
        postJson("/api/departments", """
                {"code":"ROADS","name":"Voirie bis"}""").andExpect(status().isConflict());
        postJson("/api/departments", """
                {"code":"ROADS","name":""}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        postJson("/api/departments", """
                {"code":"SPACE","name":"Espace"}""").andExpect(status().isBadRequest());
    }

    @Test
    void departmentWithZonesCannotBeDeleted() throws Exception {
        long zoneId = createZone("Centre-ville", "WASTE");
        mvc.perform(delete("/api/departments/WASTE")).andExpect(status().isConflict());
        mvc.perform(delete("/api/zones/" + zoneId)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/departments/WASTE")).andExpect(status().isNoContent());
        mvc.perform(get("/api/departments/WASTE")).andExpect(status().isNotFound());
    }

    @Test
    void agentLifecycleAndAvailability() throws Exception {
        long centre = createZone("Centre-ville", "ROADS");
        long nord = createZone("Nord", "ROADS");
        long otherDeptZone = createZone("Lac", "WATER");

        long sami = createAgent("kc-sami", "Sami Ben Ali", "ROADS", centre);
        long amira = createAgent("kc-amira", "Amira Trabelsi", "ROADS", nord);
        createAgent("kc-noor", "Noor Haddad", "ROADS", null);

        // Les 3 agents de ROADS sont disponibles ; filtre par zone.
        mvc.perform(get("/api/agents/available").param("dept", "ROADS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/agents/available").param("dept", "ROADS").param("zone", String.valueOf(centre)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Sami Ben Ali"));
        mvc.perform(get("/api/agents/available").param("dept", "NOPE")).andExpect(status().isNotFound());

        // Un agent indisponible disparaît de la liste.
        mvc.perform(patch("/api/agents/" + sami + "/availability")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"available\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.available").value(false));
        mvc.perform(get("/api/agents/available").param("dept", "ROADS"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(patch("/api/agents/9999/availability")
                .contentType(MediaType.APPLICATION_JSON).content("{\"available\":true}"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/departments/ROADS/agents")).andExpect(jsonPath("$", hasSize(3)));

        // Références invalides : 400 ; compte Keycloak en double : 409.
        postJson("/api/agents", agentJson("kc-x", "X", "ROADS", otherDeptZone)).andExpect(status().isBadRequest());
        postJson("/api/agents", agentJson("kc-x", "X", "ROADS", 9999L)).andExpect(status().isBadRequest());
        postJson("/api/agents", agentJson("kc-x", "X", "NOPE", null)).andExpect(status().isBadRequest());
        postJson("/api/agents", agentJson("kc-amira", "Autre", "ROADS", null)).andExpect(status().isConflict());

        // Une zone avec des agents ne peut pas être supprimée.
        mvc.perform(delete("/api/zones/" + nord)).andExpect(status().isConflict());
        mvc.perform(get("/api/agents/" + amira)).andExpect(jsonPath("$.zoneName").value("Nord"));
    }

    @Test
    void interventionEventsUpdateLoadAndOrdering() throws Exception {
        long sami = createAgent("kc-sami", "Sami Ben Ali", "LIGHTING", null);
        long amira = createAgent("kc-amira", "Amira Trabelsi", "LIGHTING", null);

        agentService.applyInterventionStatus(event("i-1", String.valueOf(sami), "PLANNED")); // pas encore affectée
        agentService.applyInterventionStatus(event("i-1", String.valueOf(sami), "ASSIGNED"));
        agentService.applyInterventionStatus(event("i-1", String.valueOf(sami), "ASSIGNED"));    // doublon : ignoré
        agentService.applyInterventionStatus(event("i-1", String.valueOf(sami), "IN_PROGRESS")); // reste active
        assertLoad(sami, 1);

        // Le moins chargé (Amira) passe en premier.
        mvc.perform(get("/api/agents/available").param("dept", "LIGHTING"))
                .andExpect(jsonPath("$[0].id").value(amira));

        // Réaffectation, agent désigné par son keycloakId : la charge passe de Sami à Amira.
        agentService.applyInterventionStatus(event("i-1", "kc-amira", "IN_PROGRESS"));
        assertLoad(sami, 0);
        assertLoad(amira, 1);

        // Agent inconnu : rien ne change.
        agentService.applyInterventionStatus(event("i-2", "999", "ASSIGNED"));
        assertLoad(sami, 0);

        agentService.applyInterventionStatus(event("i-1", "kc-amira", "DONE"));
        agentService.applyInterventionStatus(event("i-1", "kc-amira", "DONE")); // doublon : jamais négatif
        assertLoad(amira, 0);
    }

    private void assertLoad(long agentId, int activeJobs) throws Exception {
        mvc.perform(get("/api/agents/" + agentId)).andExpect(jsonPath("$.activeJobs").value(activeJobs));
    }

    private static InterventionStatusChangedEvent event(String interventionId, String agentId, String status) {
        return new InterventionStatusChangedEvent(interventionId, "r-1", agentId, status);
    }

    private long createZone(String name, String dept) throws Exception {
        String body = postJson("/api/zones", """
                {"name":"%s","district":"Tunis","departmentCode":"%s"}""".formatted(name, dept))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private long createAgent(String keycloakId, String name, String dept, Long zoneId) throws Exception {
        String body = postJson("/api/agents", agentJson(keycloakId, name, dept, zoneId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.activeJobs").value(0))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        JsonNode node = json.readTree(body);
        return node.get("id").asLong();
    }

    private static String agentJson(String keycloakId, String name, String dept, Long zoneId) {
        return """
                {"keycloakId":"%s","fullName":"%s","departmentCode":"%s","zoneId":%s}"""
                .formatted(keycloakId, name, dept, zoneId == null ? "null" : zoneId);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
