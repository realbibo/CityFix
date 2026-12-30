package tn.esprit.cityfix.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.department.entity.DepartmentCode;
import tn.esprit.cityfix.department.entity.Zone;

/** Corps de requête et de réponse pour les zones. */
public final class ZoneDtos {

    private ZoneDtos() {
    }

    public record CreateZoneRequest(
            @Schema(example = "Centre-ville") @NotBlank @Size(max = 100) String name,
            @Schema(example = "Tunis Médina") @Size(max = 100) String district,
            @Schema(example = "ROADS") @NotBlank String departmentCode) {
    }

    public record ZoneResponse(Long id, String name, String district, Long departmentId, DepartmentCode departmentCode) {

        public static ZoneResponse from(Zone z) {
            return new ZoneResponse(z.getId(), z.getName(), z.getDistrict(),
                    z.getDepartment().getId(), z.getDepartment().getCode());
        }
    }
}
