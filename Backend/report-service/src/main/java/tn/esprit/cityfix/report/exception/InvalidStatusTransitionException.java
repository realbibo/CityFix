package tn.esprit.cityfix.report.exception;

import tn.esprit.cityfix.report.domain.ReportStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(ReportStatus from, ReportStatus to) {
        super("Transition interdite : " + from + " → " + to + " (autorisées : " + from.nextAllowed() + ")");
    }

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
