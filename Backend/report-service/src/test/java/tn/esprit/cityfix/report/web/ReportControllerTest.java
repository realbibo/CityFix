package tn.esprit.cityfix.report.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.cityfix.report.domain.Report;
import tn.esprit.cityfix.report.domain.ReportStatus;
import tn.esprit.cityfix.report.exception.ForbiddenException;
import tn.esprit.cityfix.report.exception.InvalidStatusTransitionException;
import tn.esprit.cityfix.report.exception.ReportNotFoundException;
import tn.esprit.cityfix.report.service.ReportService;

import org.springframework.data.mongodb.core.geo.GeoJsonPoint;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    ReportService service;

    private static final String VALID = """
            {"title":"Nid-de-poule","description":"Trou dangereux devant l'école",
             "category":"ROADS","latitude":36.8065,"longitude":10.1815}""";

    private Report sample() {
        Report r = new Report();
        r.setId("r1");
        r.setTitle("Nid-de-poule");
        r.setDescription("Trou dangereux");
        r.setCitizenId("citizen-1");
        r.setLocation(new GeoJsonPoint(10.1815, 36.8065));
        r.changeStatus(ReportStatus.SUBMITTED, "citizen-1", "créé");
        return r;
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(any(), eq("citizen-1"))).thenReturn(sample());

        mvc.perform(post("/api/reports").header("X-User-Id", "citizen-1")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/reports/r1"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.latitude").value(36.8065))
                .andExpect(jsonPath("$.longitude").value(10.1815));
    }

    @Test
    void createRejectsInvalidBodyWith400() throws Exception {
        mvc.perform(post("/api/reports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"latitude\":120}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.latitude").exists())
                .andExpect(jsonPath("$.errors.longitude").exists());
    }

    @Test
    void unknownReportReturns404() throws Exception {
        when(service.get("nope")).thenThrow(new ReportNotFoundException("nope"));
        mvc.perform(get("/api/reports/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Signalement introuvable"));
    }

    @Test
    void invalidTransitionReturns409() throws Exception {
        when(service.changeStatus(eq("r1"), any(), any()))
                .thenThrow(new InvalidStatusTransitionException(ReportStatus.SUBMITTED, ReportStatus.RESOLVED));
        mvc.perform(patch("/api/reports/r1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownStatusValueReturns400() throws Exception {
        mvc.perform(patch("/api/reports/r1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FIXED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void myReportsRequireUserHeader() throws Exception {
        mvc.perform(get("/api/reports/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void deleteByStrangerReturns403AndAdminRoleIsPassed() throws Exception {
        doThrow(new ForbiddenException("non")).when(service).delete("r1", "intruder", false);
        mvc.perform(delete("/api/reports/r1").header("X-User-Id", "intruder"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/reports/r1").header("X-User-Id", "boss").header("X-User-Roles", "CITIZEN, admin"))
                .andExpect(status().isNoContent());
        verify(service).delete("r1", "boss", true);
    }

    @Test
    void badNearParameterReturns400() throws Exception {
        when(service.search(any(), any(), eq("abc"), any(Double.class), any(Integer.class), any(Integer.class)))
                .thenThrow(new IllegalArgumentException("near invalide"));
        mvc.perform(get("/api/reports").param("near", "abc"))
                .andExpect(status().isBadRequest());
    }
}
