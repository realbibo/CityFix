package tn.esprit.cityfix.report.exception;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(String id) {
        super("Signalement introuvable : " + id);
    }
}
