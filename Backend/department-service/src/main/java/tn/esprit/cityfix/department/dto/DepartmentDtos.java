package tn.esprit.cityfix.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.DepartmentCode;

/** Corps de requête et de réponse pour les départements. */
public final class DepartmentDtos {

    private DepartmentDtos() {
    }

    public record CreateDepartmentRequest(
            @Schema(example = "ROADS") @NotNull DepartmentCode code,
            @Schema(example = "Voirie") @NotBlank @Size(max = 100) String name,
            @Schema(example = "voirie@cityfix.tn") @Email @Size(max = 150) String email,
            @Schema(example = "+216 71 000 001") @Pattern(regexp = "^[+0-9 ()-]{6,30}$") String phone) {
    }

    public record UpdateDepartmentRequest(
            @NotBlank @Size(max = 100) String name,
            @Email @Size(max = 150) String email,
            @Pattern(regexp = "^[+0-9 ()-]{6,30}$") String phone) {
    }

    public record DepartmentResponse(Long id, DepartmentCode code, String name, String email, String phone) {

        public static DepartmentResponse from(Department d) {
            return new DepartmentResponse(d.getId(), d.getCode(), d.getName(), d.getEmail(), d.getPhone());
        }
    }
}
