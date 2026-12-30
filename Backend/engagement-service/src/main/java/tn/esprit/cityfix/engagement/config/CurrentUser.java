package tn.esprit.cityfix.engagement.config;

import tn.esprit.cityfix.engagement.exception.ApiException;

import java.util.Arrays;

/**
 * Appelant, lu dans les en-têtes que la Gateway remplit après avoir vérifié le JWT Keycloak.
 * L'identité n'est jamais lue dans le corps de la requête : un citoyen ne peut pas voter pour un autre.
 */
public record CurrentUser(String id, String name, boolean admin) {

    public static final String ID_HEADER = "X-User-Id";
    public static final String NAME_HEADER = "X-User-Name";
    public static final String ROLES_HEADER = "X-User-Roles";

    static CurrentUser fromHeaders(String id, String name, String roles) {
        if (id == null || id.isBlank()) {
            throw ApiException.unauthorized();
        }
        boolean admin = roles != null && Arrays.stream(roles.split(","))
                .anyMatch(r -> r.trim().equalsIgnoreCase("ADMIN"));
        return new CurrentUser(id, name, admin);
    }

    public void requireOwner(String ownerId) {
        if (!id.equals(ownerId)) {
            throw ApiException.forbidden("Seul l'auteur peut modifier ce contenu.");
        }
    }

    public void requireOwnerOrAdmin(String ownerId) {
        if (!admin && !id.equals(ownerId)) {
            throw ApiException.forbidden("Seul l'auteur ou un administrateur peut supprimer ce contenu.");
        }
    }
}
