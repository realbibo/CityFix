package tn.esprit.cityfix.department.entity;

import java.util.Locale;
import java.util.Optional;

/** Les 5 catégories du MVP, une par département municipal. */
public enum DepartmentCode {
    ROADS,
    LIGHTING,
    WASTE,
    WATER,
    GREEN;

    /** Lit un code sans tenir compte de la casse ; vide si le code est inconnu. */
    public static Optional<DepartmentCode> parse(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
