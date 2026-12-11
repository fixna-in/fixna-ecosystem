package in.fixna.platform.identity.session;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import in.fixna.platform.common.web.RateLimiter;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CentralAuthRateLimitFilter: credential endpoints + authenticated
 * mutations on /api/v1/platform/auth/** are limited per IP+route (429
 * RATE_LIMIT_EXCEEDED + Retry-After); reads and non-central paths pass.
 */
class CentralAuthRateLimitFilterTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private static MockHttpServletRequest request(String method, String uri, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRemoteAddr(ip);
        return request;
    }

    private static CentralAuthRateLimitFilter filter(int quota) {
        return new CentralAuthRateLimitFilter(new RateLimiter(quota, Duration.ofMinutes(1)));
    }

    @Test
    void credentialEndpointsAreLimitedPerIpAndRoute() throws Exception {
        var filter = filter(1);
        CountingChain chain = new CountingChain();

        for (String path : new String[] {
                "/api/v1/platform/auth/login",
                "/api/v1/platform/auth/signup",
                "/api/v1/platform/auth/google",
                "/api/v1/platform/auth/legacy/signup",
                "/api/v1/platform/auth/platform/login"}) {
            filter.doFilter(request("POST", path, "10.0.0.1"), new MockHttpServletResponse(), chain);
            MockHttpServletResponse blocked = new MockHttpServletResponse();
            filter.doFilter(request("POST", path, "10.0.0.1"), blocked, chain);
            assertThat(blocked.getStatus()).as(path).isEqualTo(429);
        }
        filter.doFilter(request("POST", "/api/v1/platform/auth/login", "10.0.0.2"), new MockHttpServletResponse(), chain);
        filter.doFilter(request("POST", "/api/v1/platform/auth/signup", "10.0.0.2"), new MockHttpServletResponse(), chain);

        assertThat(chain.hits).isEqualTo(7);
    }

    @Test
    void overQuotaYieldsStandardEnvelopeWithRetryAfter() throws Exception {
        var filter = filter(1);
        CountingChain chain = new CountingChain();

        filter.doFilter(request("POST", "/api/v1/platform/auth/login", "10.0.0.9"), new MockHttpServletResponse(), chain);
        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(request("POST", "/api/v1/platform/auth/login", "10.0.0.9"), blocked, chain);

        assertThat(chain.hits).isEqualTo(1);
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getHeader("Retry-After")).isNotNull();
        assertThat(blocked.getContentType()).contains("application/json");
        JsonNode body = mapper.readTree(blocked.getContentAsByteArray());
        assertThat(body.get("code").asText()).isEqualTo("RATE_LIMIT_EXCEEDED");
        assertThat(body.get("status").asInt()).isEqualTo(429);
        assertThat(body.get("path").asText()).isEqualTo("/api/v1/platform/auth/login");
    }

    @Test
    void authenticatedMutationsAreLimitedReadsAreNot() throws Exception {
        var filter = filter(1);
        CountingChain chain = new CountingChain();

        for (String path : new String[] {
                "/api/v1/platform/auth/logout",
                "/api/v1/platform/auth/logout-all",
                "/api/v1/platform/auth/sessions/revoke"}) {
            filter.doFilter(request("POST", path, "10.0.0.3"), new MockHttpServletResponse(), chain);
            MockHttpServletResponse blocked = new MockHttpServletResponse();
            filter.doFilter(request("POST", path, "10.0.0.3"), blocked, chain);
            assertThat(blocked.getStatus()).as(path).isEqualTo(429);
        }

        for (int i = 0; i < 10; i++) {
            filter.doFilter(request("GET", "/api/v1/platform/auth/me", "10.0.0.3"), new MockHttpServletResponse(), chain);
            filter.doFilter(request("GET", "/api/v1/platform/auth/sessions", "10.0.0.3"), new MockHttpServletResponse(), chain);
        }

        assertThat(chain.hits).isEqualTo(23);
    }

    @Test
    void nonCentralPathsAreNeverLimited() throws Exception {
        var filter = filter(1);
        CountingChain chain = new CountingChain();

        for (int i = 0; i < 10; i++) {
            filter.doFilter(request("POST", "/api/v1/localboost/auth/login", "10.0.0.4"), new MockHttpServletResponse(), chain);
            filter.doFilter(request("POST", "/api/v1/platform/products", "10.0.0.4"), new MockHttpServletResponse(), chain);
            filter.doFilter(request("POST", "/api/v1/consulting/portal/auth/login", "10.0.0.4"), new MockHttpServletResponse(), chain);
        }

        assertThat(chain.hits).isEqualTo(30);
    }

    @Test
    void concurrentBurstStaysWithinQuota() throws Exception {
        int quota = 20;
        var filter = filter(quota);
        CountingChain chain = new CountingChain();
        int threads = 40;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(threads);
        try {
            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    filter.doFilter(
                            request("POST", "/api/v1/platform/auth/login", "10.0.0.5"),
                            new MockHttpServletResponse(), chain);
                    return null;
                });
            }
            ready.await();
            start.countDown();
            pool.shutdown();
            assertThat(pool.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
        }

        assertThat(chain.hits).isLessThanOrEqualTo(quota);
        assertThat(chain.hits).isGreaterThan(0);
    }

    private static final class CountingChain implements FilterChain {
        int hits;

        @Override
        public synchronized void doFilter(ServletRequest request, ServletResponse response)
                throws IOException, ServletException {
            hits++;
        }
    }
}
