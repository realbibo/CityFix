package tn.esprit.cityfix.engagement.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Erreur métier associée à un code HTTP ; convertie en Problem Details par GlobalExceptionHandler. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String title;

    private ApiException(HttpStatus status, String title, String detail) {
        super(detail);
        this.status = status;
        this.title = title;
    }

    public static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Utilisateur non identifié",
                "Identité absente : passez par l'API Gateway avec un token.");
    }

    public static ApiException forbidden(String detail) {
        return new ApiException(HttpStatus.FORBIDDEN, "Action interdite", detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(HttpStatus.NOT_FOUND, "Ressource introuvable", detail);
    }

    public static ApiException conflict(String detail) {
        return new ApiException(HttpStatus.CONFLICT, "Conflit", detail);
    }

    public static ApiException unprocessable(String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Règle métier non respectée", detail);
    }

    public static ApiException unavailable(String detail) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Service dépendant indisponible", detail);
    }
}
