package tn.esprit.cityfix.report.domain;

import java.time.Instant;

/** Entrée de l'historique, embarquée dans le document Report. */
public record StatusChange(ReportStatus status, Instant changedAt, String changedBy, String comment) {
}
