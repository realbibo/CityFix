package tn.esprit.cityfix.report.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'un signalement.
 * SUBMITTED → CLASSIFIED → IN_PROGRESS → RESOLVED, et REJECTED avant le début des travaux.
 */
public enum ReportStatus {
    SUBMITTED, CLASSIFIED, IN_PROGRESS, RESOLVED, REJECTED;

    public Set<ReportStatus> nextAllowed() {
        return switch (this) {
            // IN_PROGRESS directement : l'IA peut être indisponible, l'intervention démarre quand même
            case SUBMITTED -> EnumSet.of(CLASSIFIED, IN_PROGRESS, REJECTED);
            case CLASSIFIED -> EnumSet.of(IN_PROGRESS, REJECTED);
            case IN_PROGRESS -> EnumSet.of(RESOLVED);
            case RESOLVED, REJECTED -> EnumSet.noneOf(ReportStatus.class);
        };
    }

    public boolean canMoveTo(ReportStatus target) {
        return nextAllowed().contains(target);
    }
}
