package tn.esprit.cityfix.sla.client;

public class DepartmentNotFoundException extends RuntimeException {

    public DepartmentNotFoundException(String code) {
        super("Département " + code + " introuvable");
    }
}
