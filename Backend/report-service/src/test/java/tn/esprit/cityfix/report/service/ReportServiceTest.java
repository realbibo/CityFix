package tn.esprit.cityfix.report.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import tn.esprit.cityfix.report.domain.Category;
import tn.esprit.cityfix.report.domain.Priority;
import tn.esprit.cityfix.report.domain.Report;
import tn.esprit.cityfix.report.domain.ReportStatus;
import tn.esprit.cityfix.report.dto.CreateReportRequest;
import tn.esprit.cityfix.report.dto.UpdateStatusRequest;
import tn.esprit.cityfix.report.exception.ForbiddenException;
import tn.esprit.cityfix.report.exception.InvalidStatusTransitionException;
import tn.esprit.cityfix.report.exception.ReportNotFoundException;
import tn.esprit.cityfix.report.messaging.Events;
import tn.esprit.cityfix.report.messaging.ReportEventPublisher;
import tn.esprit.cityfix.report.repository.ReportRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    ReportRepository repository;
    @Mock
    MongoTemplate mongo;
    @Mock
    ReportEventPublisher publisher;
    @InjectMocks
    ReportService service;

    Report report;

    @BeforeEach
    void setUp() {
        report = new Report();
        report.setId("r1");
        report.setCitizenId("citizen-1");
        report.changeStatus(ReportStatus.SUBMITTED, "citizen-1", "créé");
    }

    private CreateReportRequest request() {
        return new CreateReportRequest("Nid-de-poule", "Trou dangereux", Category.ROADS,
                List.of("https://img/1.jpg"), 36.8, 10.18, "Tunis");
    }

    @Test
    void createSavesFirstThenPublishes() {
        when(repository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));
        when(publisher.publishCreated(any())).thenReturn(true);

        Report saved = service.create(request(), "citizen-1");

        var order = inOrder(repository, publisher);
        order.verify(repository).save(any());
        order.verify(publisher).publishCreated(saved);
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.SUBMITTED);
        assertThat(saved.getLocation().getX()).isEqualTo(10.18); // GeoJSON : [longitude, latitude]
        assertThat(saved.getLocation().getY()).isEqualTo(36.8);
        assertThat(saved.isCreatedEventPublished()).isTrue();
    }

    @Test
    void createKeepsEventInOutboxWhenRabbitIsDown() {
        when(repository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));
        when(publisher.publishCreated(any())).thenReturn(false);

        Report saved = service.create(request(), "citizen-1");

        assertThat(saved.isCreatedEventPublished()).isFalse();
        verify(repository, times(1)).save(any());
    }

    @Test
    void getUnknownReportThrows404() {
        when(repository.findById("nope")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("nope")).isInstanceOf(ReportNotFoundException.class);
    }

    @Test
    void invalidTransitionIsRejected() {
        when(repository.findById("r1")).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.changeStatus("r1", new UpdateStatusRequest(ReportStatus.RESOLVED, null), "admin"))
                .isInstanceOf(InvalidStatusTransitionException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void validTransitionIsRecordedInHistory() {
        when(repository.findById("r1")).thenReturn(Optional.of(report));
        when(repository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        Report r = service.changeStatus("r1", new UpdateStatusRequest(ReportStatus.REJECTED, "Doublon"), "admin");

        assertThat(r.getStatus()).isEqualTo(ReportStatus.REJECTED);
        assertThat(r.getHistory()).last().satisfies(h -> {
            assertThat(h.changedBy()).isEqualTo("admin");
            assertThat(h.comment()).isEqualTo("Doublon");
        });
    }

    @Test
    void onlyAuthorOrAdminCanDelete() {
        when(repository.findById("r1")).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.delete("r1", "someone-else", false)).isInstanceOf(ForbiddenException.class);

        service.delete("r1", "citizen-1", false);
        verify(repository).delete(report);
    }

    @Test
    void authorCannotDeleteReportAlreadyInProgress() {
        report.changeStatus(ReportStatus.IN_PROGRESS, "x", null);
        when(repository.findById("r1")).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.delete("r1", "citizen-1", false))
                .isInstanceOf(InvalidStatusTransitionException.class);
        service.delete("r1", "admin-1", true);
        verify(repository).delete(report);
    }

    @Test
    void classificationFillsCategoryPriorityAndDepartment() {
        when(repository.findById("r1")).thenReturn(Optional.of(report));

        service.applyClassification(new Events.ReportClassified("r1", "lighting", "HIGH", "LIGHTING", 0.92));

        assertThat(report.getCategory()).isEqualTo(Category.LIGHTING);
        assertThat(report.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(report.getDepartmentCode()).isEqualTo("LIGHTING");
        assertThat(report.getStatus()).isEqualTo(ReportStatus.CLASSIFIED);
        verify(repository).save(report);
    }

    @Test
    void interventionDoneResolvesTheReport() {
        report.changeStatus(ReportStatus.CLASSIFIED, "ai", null);
        when(repository.findById("r1")).thenReturn(Optional.of(report));

        service.applyInterventionStatus(new Events.InterventionStatusChanged("i1", "r1", "a1", "DONE"));

        assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(report.getHistory()).extracting(h -> h.status())
                .containsSubsequence(ReportStatus.CLASSIFIED, ReportStatus.IN_PROGRESS, ReportStatus.RESOLVED);
    }

    @Test
    void replayedInterventionEventIsIgnored() {
        report.changeStatus(ReportStatus.IN_PROGRESS, "x", null);
        when(repository.findById("r1")).thenReturn(Optional.of(report));

        service.applyInterventionStatus(new Events.InterventionStatusChanged("i1", "r1", "a1", "IN_PROGRESS"));

        verify(repository, never()).save(any());
    }

    @Test
    void votesAndSlaBreachRaisePriority() {
        when(repository.findById("r1")).thenReturn(Optional.of(report));

        service.applyPriorityBoost(new Events.PriorityBoosted("r1", 10));
        assertThat(report.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(report.getVotes()).isEqualTo(10);

        service.applySlaBreach(new Events.SlaBreached("r1", "ROADS", 1));
        assertThat(report.getPriority()).isEqualTo(Priority.CRITICAL);
        assertThat(report.isSlaBreached()).isTrue();
    }

    @Test
    void nearParameterIsValidated() {
        assertThat(ReportService.parsePoint("36.8,10.18").getX()).isEqualTo(10.18);
        assertThatThrownBy(() -> ReportService.parsePoint("abc")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReportService.parsePoint("95,10")).isInstanceOf(IllegalArgumentException.class);
    }
}
