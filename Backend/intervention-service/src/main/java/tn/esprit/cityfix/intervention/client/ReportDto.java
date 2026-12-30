package tn.esprit.cityfix.intervention.client;

/** Les seuls champs du signalement dont Intervention a besoin pour planifier (le reste est ignoré). */
public record ReportDto(String id, String title, String status, String category, String priority,
                        String departmentCode, Double latitude, Double longitude, String address) {
}
