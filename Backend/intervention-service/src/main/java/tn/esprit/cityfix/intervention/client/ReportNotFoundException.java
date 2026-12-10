package tn.esprit.cityfix.intervention.client;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(String id) {
        super("Signalement introuvable : " + id);
    }
}
