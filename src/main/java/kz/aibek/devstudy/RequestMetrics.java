package kz.aibek.devstudy;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

@Component
public class RequestMetrics extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestMetrics.class);
    private final MeterRegistry registry;

    public RequestMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            Duration took = Duration.ofNanos(System.nanoTime() - start);
            Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            String route = pattern == null ? "unmatched" : pattern.toString();
            String method = request.getMethod();
            String code = Integer.toString(response.getStatus());

            Counter.builder("http.requests")
                    .description("Requests served, by method, route and status code.")
                    .tags("method", method, "route", route, "code", code)
                    .register(registry)
                    .increment();

            Timer.builder("http.request.duration")
                    .description("Time to answer a request, in seconds.")
                    .tags("method", method, "route", route)
                    .serviceLevelObjectives(Duration.ofMillis(5), Duration.ofMillis(10),
                            Duration.ofMillis(25), Duration.ofMillis(50), Duration.ofMillis(100),
                            Duration.ofMillis(250), Duration.ofMillis(500), Duration.ofSeconds(1),
                            Duration.ofMillis(2500), Duration.ofSeconds(5))
                    .register(registry)
                    .record(took);

            log.info("request method={} route={} status={} duration_s={}", method, route,
                    code, took.toNanos() / 1e9);
        }
    }
}
