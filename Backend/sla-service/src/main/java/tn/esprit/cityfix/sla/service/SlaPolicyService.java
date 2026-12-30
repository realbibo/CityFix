package tn.esprit.cityfix.sla.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.sla.config.SlaProperties;
import tn.esprit.cityfix.sla.dto.PolicyDtos.PolicyResponse;
import tn.esprit.cityfix.sla.dto.PolicyDtos.UpdatePolicyRequest;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaPolicy;
import tn.esprit.cityfix.sla.exception.ApiException;
import tn.esprit.cityfix.sla.repository.SlaPolicyRepository;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class SlaPolicyService {

    /** Catégories = codes des départements (department-service). */
    public static final List<String> CATEGORIES = List.of("ROADS", "LIGHTING", "WASTE", "WATER", "GREEN");

    /** Délai appliqué si aucune politique ne correspond (catégorie inconnue envoyée par un autre service). */
    static final int DEFAULT_DELAY = 72;

    /** Délai et seuil d'alerte effectifs d'un signalement. */
    public record SlaTerms(Duration delay, double warningThreshold) {
    }

    private final SlaPolicyRepository repository;
    private final SlaProperties properties;

    public SlaPolicyService(SlaPolicyRepository repository, SlaProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public List<PolicyResponse> findAll(String category) {
        List<SlaPolicy> policies = category == null || category.isBlank()
                ? repository.findAll()
                : repository.findByCategory(normalize(category));
        return policies.stream()
                .sorted(Comparator.comparing(SlaPolicy::getCategory)
                        .thenComparing(p -> p.getPriority().ordinal(), Comparator.reverseOrder()))
                .map(PolicyResponse::of)
                .toList();
    }

    public PolicyResponse update(String category, UpdatePolicyRequest request) {
        String code = normalize(category);
        if (!CATEGORIES.contains(code)) {
            throw ApiException.notFound("Catégorie " + category + " inconnue (ROADS, LIGHTING, WASTE, WATER, GREEN)");
        }
        SlaPolicy policy = repository.findByCategoryAndPriority(code, request.priority())
                .orElseThrow(() -> ApiException.notFound(
                        "Aucune politique pour " + code + " / " + request.priority()));
        policy.setMaxDelayHours(request.maxDelayHours());
        if (request.warningThreshold() != null) {
            policy.setWarningThreshold(request.warningThreshold());
        }
        return PolicyResponse.of(policy);
    }

    /** Délai à appliquer ; une catégorie sans politique reçoit le délai par défaut au lieu d'être perdue. */
    @Transactional(readOnly = true)
    public SlaTerms termsFor(String category, Priority priority) {
        return repository.findByCategoryAndPriority(normalize(category), priority)
                .map(p -> new SlaTerms(properties.toDuration(p.getMaxDelayHours()), p.getWarningThreshold()))
                .orElseGet(() -> new SlaTerms(properties.toDuration(DEFAULT_DELAY),
                        properties.getDefaultWarningThreshold()));
    }

    static String normalize(String category) {
        return category == null ? "" : category.trim().toUpperCase(Locale.ROOT);
    }
}
