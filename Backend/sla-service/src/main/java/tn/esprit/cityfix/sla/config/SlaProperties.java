package tn.esprit.cityfix.sla.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

/**
 * Réglages SLA de application.yml (cityfix.sla.*).
 * Les délais des politiques sont exprimés en {@code time-unit} : HOURS en vrai, MINUTES en démo.
 */
@Component
public class SlaProperties {

    private final ChronoUnit timeUnit;
    private final double defaultWarningThreshold;
    private final long secondEscalationAfter;

    public SlaProperties(@Value("${cityfix.sla.time-unit:HOURS}") ChronoUnit timeUnit,
                         @Value("${cityfix.sla.default-warning-threshold:0.75}") double defaultWarningThreshold,
                         @Value("${cityfix.sla.second-escalation-after:24}") long secondEscalationAfter) {
        this.timeUnit = timeUnit;
        this.defaultWarningThreshold = defaultWarningThreshold;
        this.secondEscalationAfter = secondEscalationAfter;
    }

    /** Convertit un délai de politique (ex. 4) en durée réelle (4 h, ou 4 min en démo). */
    public Duration toDuration(long units) {
        return Duration.of(units, timeUnit);
    }

    public ChronoUnit getTimeUnit() {
        return timeUnit;
    }

    public double getDefaultWarningThreshold() {
        return defaultWarningThreshold;
    }

    /** Durée après l'échéance au-delà de laquelle on escalade à l'administrateur (niveau 2). */
    public Duration getSecondEscalationAfter() {
        return toDuration(secondEscalationAfter);
    }
}
