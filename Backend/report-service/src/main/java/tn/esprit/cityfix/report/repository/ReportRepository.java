package tn.esprit.cityfix.report.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.cityfix.report.domain.Report;

import java.util.List;

public interface ReportRepository extends MongoRepository<Report, String> {

    List<Report> findByCitizenId(String citizenId, Sort sort);

    /** Outbox : signalements dont l'événement ReportCreated n'a pas encore été publié. */
    List<Report> findTop50ByCreatedEventPublishedFalse();
}
