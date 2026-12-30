package tn.esprit.cityfix.report.dto;

import tn.esprit.cityfix.report.domain.Category;
import tn.esprit.cityfix.report.domain.Priority;
import tn.esprit.cityfix.report.domain.Report;
import tn.esprit.cityfix.report.domain.ReportStatus;
import tn.esprit.cityfix.report.domain.StatusChange;

import java.time.Instant;
import java.util.List;

public record ReportResponse(
        String id,
        String title,
        String description,
        Category category,
        Priority priority,
        String departmentCode,
        Double aiConfidence,
        List<String> photos,
        Double latitude,
        Double longitude,
        String address,
        ReportStatus status,
        List<StatusChange> history,
        String citizenId,
        int votes,
        boolean slaBreached,
        Instant createdAt,
        Instant updatedAt
) {
    public static ReportResponse from(Report r) {
        Double lat = r.getLocation() == null ? null : r.getLocation().getY();
        Double lng = r.getLocation() == null ? null : r.getLocation().getX();
        return new ReportResponse(r.getId(), r.getTitle(), r.getDescription(), r.getCategory(), r.getPriority(),
                r.getDepartmentCode(), r.getAiConfidence(), List.copyOf(r.getPhotos()), lat, lng, r.getAddress(),
                r.getStatus(), List.copyOf(r.getHistory()), r.getCitizenId(), r.getVotes(), r.isSlaBreached(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
