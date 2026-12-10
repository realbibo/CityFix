package tn.esprit.cityfix.report.domain;

public enum Priority {
    LOW, MEDIUM, HIGH, CRITICAL;

    /** Un cran au-dessus (utilisé quand les votes des citoyens augmentent la priorité). */
    public Priority raise() {
        return this == CRITICAL ? CRITICAL : values()[ordinal() + 1];
    }
}
