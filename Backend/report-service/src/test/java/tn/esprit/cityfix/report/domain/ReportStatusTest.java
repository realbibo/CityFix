package tn.esprit.cityfix.report.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.esprit.cityfix.report.domain.ReportStatus.*;

class ReportStatusTest {

    @Test
    void normalLifecycleIsAllowed() {
        assertThat(SUBMITTED.canMoveTo(CLASSIFIED)).isTrue();
        assertThat(CLASSIFIED.canMoveTo(IN_PROGRESS)).isTrue();
        assertThat(IN_PROGRESS.canMoveTo(RESOLVED)).isTrue();
    }

    @Test
    void cannotSkipOrGoBack() {
        assertThat(SUBMITTED.canMoveTo(RESOLVED)).isFalse();
        assertThat(IN_PROGRESS.canMoveTo(SUBMITTED)).isFalse();
        assertThat(IN_PROGRESS.canMoveTo(REJECTED)).isFalse();
    }

    @Test
    void finalStatesAreTerminal() {
        assertThat(RESOLVED.nextAllowed()).isEmpty();
        assertThat(REJECTED.nextAllowed()).isEmpty();
    }

    @Test
    void priorityRaisesOneStepAndStopsAtCritical() {
        assertThat(Priority.MEDIUM.raise()).isEqualTo(Priority.HIGH);
        assertThat(Priority.CRITICAL.raise()).isEqualTo(Priority.CRITICAL);
    }
}
