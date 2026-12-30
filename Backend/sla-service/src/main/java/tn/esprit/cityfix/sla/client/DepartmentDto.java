package tn.esprit.cityfix.sla.client;

/** Ce que department-service renvoie sur GET /api/departments/{code} (champs inconnus ignorés). */
public record DepartmentDto(Long id, String code, String name, String email, String phone) {
}
