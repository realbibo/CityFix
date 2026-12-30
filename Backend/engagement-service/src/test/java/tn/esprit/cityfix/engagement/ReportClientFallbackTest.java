package tn.esprit.cityfix.engagement;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.esprit.cityfix.engagement.client.ReportClientFallback;
import tn.esprit.cityfix.engagement.exception.ApiException;

import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ReportClientFallbackTest {

    @Test
    void unknownReportStaysNotFound() {
        Request request = Request.create(Request.HttpMethod.GET, "/api/reports/x", Map.of(), null, null, null);
        assertThat(statusFor(new FeignException.NotFound("404", request, null, null))).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void outageBecomesServiceUnavailable() {
        assertThat(statusFor(new TimeoutException())).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static HttpStatus statusFor(Throwable cause) {
        return catchThrowableOfType(ApiException.class,
                () -> new ReportClientFallback().create(cause).getReport("x")).getStatus();
    }
}
