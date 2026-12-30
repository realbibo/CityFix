package tn.esprit.cityfix.engagement.client;

/** Les seuls champs du signalement utiles à Engagement (les autres sont ignorés). */
public record ReportDto(String id, String status, String departmentCode) {

    /** Un signalement résolu ou rejeté n'accepte plus de votes. */
    public boolean closed() {
        return resolved() || "REJECTED".equals(status);
    }

    public boolean resolved() {
        return "RESOLVED".equals(status);
    }
}
