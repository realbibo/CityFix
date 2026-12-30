package tn.esprit.cityfix.sla.client;

public class DepartmentUnavailableException extends RuntimeException {

    public DepartmentUnavailableException(String code) {
        super("Service Département indisponible (département " + code + ")");
    }
}
