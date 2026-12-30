package tn.esprit.cityfix.engagement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.cityfix.engagement.client.ReportClient;
import tn.esprit.cityfix.engagement.client.ReportDto;
import tn.esprit.cityfix.engagement.exception.ApiException;
import tn.esprit.cityfix.engagement.messaging.EngagementEventListener;
import tn.esprit.cityfix.engagement.messaging.Events;
import tn.esprit.cityfix.engagement.messaging.PriorityBoostRelay;
import tn.esprit.cityfix.engagement.repository.*;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** API complète avec une vraie base (H2) ; Signalement et RabbitMQ sont simulés. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EngagementApiTests {

    static final String OPEN = "report-open";
    static final String DONE = "report-done";

    @Autowired MockMvc mvc;
    @Autowired VoteRepository votes;
    @Autowired CommentRepository comments;
    @Autowired FeedbackRepository feedbacks;
    @Autowired CompletedInterventionRepository completed;
    @Autowired PriorityBoostRepository boosts;
    @Autowired PriorityBoostRelay relay;
    @Autowired EngagementEventListener listener;
    @MockitoBean ReportClient reports;
    @MockitoBean RabbitTemplate rabbit;

    @BeforeEach
    void reset() {
        votes.deleteAll();
        comments.deleteAll();
        feedbacks.deleteAll();
        completed.deleteAll();
        boosts.deleteAll();
        when(reports.getReport(OPEN)).thenReturn(new ReportDto(OPEN, "CLASSIFIED", "ROADS"));
        when(reports.getReport(DONE)).thenReturn(new ReportDto(DONE, "RESOLVED", "ROADS"));
        when(reports.getReport("missing")).thenThrow(ApiException.notFound("Signalement introuvable : missing"));
        when(reports.getReport("down")).thenThrow(ApiException.unavailable("Service Signalement indisponible"));
    }

    // ---------- votes ----------

    @Test
    void voteThenDuplicateThenWithdraw() throws Exception {
        vote(OPEN, "alice").andExpect(status().isCreated()).andExpect(jsonPath("$.citizenId").value("alice"));
        vote(OPEN, "alice").andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        call(HttpMethod.GET, "/api/engagement/" + OPEN, "alice", "CITIZEN", null)
                .andExpect(jsonPath("$.votes").value(1)).andExpect(jsonPath("$.votedByMe").value(true));
        call(HttpMethod.DELETE, "/api/votes/" + OPEN, "alice", "CITIZEN", null).andExpect(status().isNoContent());
        call(HttpMethod.DELETE, "/api/votes/" + OPEN, "alice", "CITIZEN", null).andExpect(status().isNotFound());
    }

    @Test
    void voteErrors() throws Exception {
        vote("missing", "alice").andExpect(status().isNotFound());
        vote(DONE, "alice").andExpect(status().isConflict());
        vote("down", "alice").andExpect(status().isServiceUnavailable());
        vote("", "alice").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.reportId").exists());
        call(HttpMethod.POST, "/api/votes", null, null, "{\"reportId\":\"" + OPEN + "\"}")
                .andExpect(status().isUnauthorized());
        assertThat(votes.count()).isZero();
    }

    @Test
    void thresholdPublishesPriorityBoostedOnlyOnce() throws Exception {
        vote(OPEN, "a");
        vote(OPEN, "b");
        relay.publishPending();
        verifyNoInteractions(rabbit);

        vote(OPEN, "c");
        relay.publishPending();
        // un vote retiré puis remis repasse le seuil : la priorité ne doit pas être relevée une seconde fois
        call(HttpMethod.DELETE, "/api/votes/" + OPEN, "c", "CITIZEN", null);
        vote(OPEN, "c").andExpect(status().isCreated());
        relay.publishPending();

        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(rabbit, times(1)).send(eq("cityfix.events"), eq(Events.PRIORITY_BOOSTED), sent.capture());
        assertThat(new String(sent.getValue().getBody(), StandardCharsets.UTF_8))
                .isEqualTo("{\"reportId\":\"" + OPEN + "\",\"votes\":3}");
        // report-service ne connaît pas nos classes : aucun en-tête __TypeId__ ne doit partir
        assertThat(sent.getValue().getMessageProperties().getHeaders()).isEmpty();
    }

    @Test
    void priorityBoostedIsKeptWhileRabbitIsDown() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("arrêté"))).doNothing()
                .when(rabbit).send(anyString(), anyString(), any(Message.class));
        for (String citizen : new String[]{"a", "b", "c"}) {
            vote(OPEN, citizen).andExpect(status().isCreated());
        }
        relay.publishPending();
        assertThat(boosts.findByPublishedFalse()).hasSize(1);
        relay.publishPending();
        assertThat(boosts.findByPublishedFalse()).isEmpty();
    }

    // ---------- commentaires ----------

    @Test
    void commentCrudAndOwnership() throws Exception {
        call(HttpMethod.POST, "/api/comments", "alice", "CITIZEN",
                "{\"reportId\":\"" + OPEN + "\",\"content\":\"  Dangereux  \"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.content").value("Dangereux"));
        String url = "/api/comments/" + comments.findAll().get(0).getId();

        call(HttpMethod.PUT, url, "bob", "CITIZEN", "{\"content\":\"x\"}").andExpect(status().isForbidden());
        call(HttpMethod.PUT, url, "root", "ADMIN", "{\"content\":\"x\"}").andExpect(status().isForbidden());
        call(HttpMethod.PUT, url, "alice", "CITIZEN", "{\"content\":\"Très dangereux\"}").andExpect(status().isOk());
        call(HttpMethod.GET, url, "bob", "CITIZEN", null)
                .andExpect(jsonPath("$.content").value("Très dangereux")).andExpect(jsonPath("$.updatedAt").exists());
        call(HttpMethod.GET, "/api/comments/me", "alice", "CITIZEN", null).andExpect(jsonPath("$", hasSize(1)));
        call(HttpMethod.DELETE, url, "bob", "CITIZEN", null).andExpect(status().isForbidden());
        call(HttpMethod.DELETE, url, "root", "ADMIN", null).andExpect(status().isNoContent());
        call(HttpMethod.GET, url, "alice", "CITIZEN", null).andExpect(status().isNotFound());
    }

    @Test
    void commentValidation() throws Exception {
        call(HttpMethod.POST, "/api/comments", "alice", "CITIZEN", "{\"reportId\":\"" + OPEN + "\",\"content\":\" \"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.content").exists());
        call(HttpMethod.POST, "/api/comments", "alice", "CITIZEN", "{oops").andExpect(status().isBadRequest());
        call(HttpMethod.GET, "/api/comments/abc", "alice", "CITIZEN", null).andExpect(status().isBadRequest());
    }

    // ---------- notes ----------

    @Test
    void ratingOpensWhenInterventionCompletedArrives() throws Exception {
        rate(OPEN, "alice", 4).andExpect(status().isUnprocessableEntity());

        // interventionId numérique (PostgreSQL côté Intervention) ; événement reçu deux fois
        Message event = message("{\"interventionId\":42,\"reportId\":\"" + OPEN + "\",\"extra\":1}");
        listener.onInterventionCompleted(event);
        listener.onInterventionCompleted(event);

        rate(OPEN, "alice", 4).andExpect(status().isCreated())
                .andExpect(jsonPath("$.interventionId").value("42"))
                .andExpect(jsonPath("$.departmentCode").value("ROADS"));
        rate(OPEN, "alice", 5).andExpect(status().isConflict());
        rate(OPEN, "bob", 6).andExpect(status().isBadRequest());
    }

    @Test
    void ratingStatsAndEdit() throws Exception {
        rate(DONE, "alice", 5).andExpect(status().isCreated());
        rate(DONE, "bob", 2).andExpect(status().isCreated());
        stats("?dept=ROADS").andExpect(jsonPath("$.count").value(2)).andExpect(jsonPath("$.average").value(3.5));
        stats("").andExpect(jsonPath("$.count").value(2));
        stats("?dept=WATER").andExpect(jsonPath("$.count").value(0)).andExpect(jsonPath("$.average").value(nullValue()));

        String url = "/api/feedbacks/" + feedbacks.findByReportIdOrderByCreatedAtDesc(DONE).get(0).getId();
        call(HttpMethod.PUT, url, "alice", "CITIZEN", "{\"rating\":4}").andExpect(status().isForbidden());
        call(HttpMethod.PUT, url, "bob", "CITIZEN", "{\"rating\":4}").andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4));
        call(HttpMethod.DELETE, url, "bob", "CITIZEN", null).andExpect(status().isNoContent());
    }

    @Test
    void unreadableEventGoesToDeadLetterQueue() {
        assertThatThrownBy(() -> listener.onInterventionCompleted(message("pas du JSON")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
        assertThatThrownBy(() -> listener.onInterventionCompleted(message("{\"interventionId\":1}")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }

    // ---------- documentation ----------

    @Test
    void openApiDocumentsErrorsAndHidesCurrentUser() throws Exception {
        String doc = mvc.perform(request(HttpMethod.GET, "/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/votes'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/votes'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/votes'].post.responses['503']").exists())
                .andReturn().getResponse().getContentAsString();
        assertThat(doc).doesNotContain("CurrentUser");
    }

    // ---------- outils ----------

    ResultActions vote(String reportId, String user) throws Exception {
        return call(HttpMethod.POST, "/api/votes", user, "CITIZEN", "{\"reportId\":\"" + reportId + "\"}");
    }

    ResultActions rate(String reportId, String user, int rating) throws Exception {
        return call(HttpMethod.POST, "/api/feedbacks", user, "CITIZEN",
                "{\"reportId\":\"" + reportId + "\",\"rating\":" + rating + "}");
    }

    ResultActions stats(String query) throws Exception {
        return call(HttpMethod.GET, "/api/feedbacks/stats" + query, "alice", "CITIZEN", null)
                .andExpect(status().isOk());
    }

    ResultActions call(HttpMethod method, String url, String user, String roles, String body) throws Exception {
        var req = request(method, url);
        if (user != null) {
            req.header("X-User-Id", user).header("X-User-Name", user).header("X-User-Roles", roles);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(req);
    }

    static Message message(String body) {
        return new Message(body.getBytes(StandardCharsets.UTF_8));
    }
}
