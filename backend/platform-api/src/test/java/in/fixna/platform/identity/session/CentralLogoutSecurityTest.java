package in.fixna.platform.identity.session;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import in.fixna.platform.common.config.SecurityConfig;
import in.fixna.platform.common.web.ApiAccessDeniedHandler;
import in.fixna.platform.consulting.client.ClientPortalMembershipRepository;
import in.fixna.platform.common.web.ApiAuthenticationEntryPoint;
import in.fixna.platform.common.web.RequestIdFilter;
import in.fixna.platform.common.web.SecurityHeadersFilter;
import in.fixna.platform.identity.auth.JwtAuthenticationFilter;
import in.fixna.platform.identity.auth.JwtProperties;
import in.fixna.platform.identity.auth.JwtService;
import in.fixna.platform.identity.controller.CentralAuthController;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.AuthService;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.identity.service.SecurityAuditService;
import in.fixna.platform.identity.service.TenantService;

/**
 * Global logout through the real security chain (mocked services, no DB):
 * logout revokes the central session server-side AND clears the cookie;
 * a revoked session cookie then fails authentication (401) on /me.
 */
@TestPropertySource(properties = {"fixna.security.jwt.secret=test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!"})
class CentralLogoutSecurityTest {

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private SessionService sessions;
    private final UUID userId = UUID.randomUUID();
    private final UUID sessionId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        System.setProperty("fixna.security.jwt.secret", "test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!");
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context)).build();
        sessions = context.getBean(SessionService.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void logoutRevokesSessionServerSideAndClearsCookie() throws Exception {
        when(sessions.validate("raw-token"))
                .thenReturn(Optional.of(new SessionService.ValidatedSession(sessionId, userId)));
        when(sessions.revokeByRawToken("raw-token")).thenReturn(true);

        mvc.perform(post("/api/v1/platform/auth/logout").cookie(new Cookie("FIXNA_SESSION", "raw-token"))
                        .header("Origin", "https://fixna.in"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("FIXNA_SESSION", 0));

        verify(sessions).revokeByRawToken("raw-token");
    }

    @Test
    void revokedSessionCookieIsRejectedAfterLogout() throws Exception {
        // After revocation, validate() is empty — the same cookie must 401.
        when(sessions.validate("raw-token")).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/platform/auth/me").cookie(new Cookie("FIXNA_SESSION", "raw-token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validSessionCookieAuthenticatesMe() throws Exception {
        when(sessions.validate("raw-token"))
                .thenReturn(Optional.of(new SessionService.ValidatedSession(sessionId, userId)));
        var users = context.getBean(UserRepository.class);
        when(users.findById(userId)).thenReturn(Optional.of(in.fixna.platform.identity.model.User.builder()
                .id(userId).name("Test User").email("test@fixna.in").build()));
        var tenants = context.getBean(TenantService.class);
        when(tenants.membershipsOfUser(userId)).thenReturn(java.util.List.of());
        mvc.perform(get("/api/v1/platform/auth/me").cookie(new Cookie("FIXNA_SESSION", "raw-token")))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedMeReturns401() throws Exception {
        mvc.perform(get("/api/v1/platform/auth/me")).andExpect(status().isUnauthorized());
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, CentralAuthController.class, JwtAuthenticationFilter.class,
            RequestIdFilter.class, SecurityHeadersFilter.class,
            ApiAuthenticationEntryPoint.class, ApiAccessDeniedHandler.class,
            SessionAuthenticationFilter.class, CookieCsrfFilter.class,
            // Post-Chunk-1/2 SecurityConfig params (no central principal in
            // these tests -> product-context filter is inert; rate limiter
            // quota is high by default and routes here are not credential
            // entry points except logout, limited but far under quota).
            CentralAuthRateLimitFilter.class, CentralProductContextFilter.class})
    static class TestConfig {
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean SessionService sessionService() { return mock(SessionService.class); }
        @Bean FixnaSessionCookieService cookieService() {
            return new FixnaSessionCookieService(new SessionProperties(
                    "FIXNA_SESSION", ".fixna.in", true, true, "Lax",
                    Duration.ofMinutes(30), Duration.ofHours(24), 10, Duration.ofMinutes(15)));
        }
        @Bean GoogleTokenVerifier googleVerifier() { return mock(GoogleTokenVerifier.class); }
        @Bean ReturnToValidator returnToValidator() {
            return new ReturnToValidator(java.util.List.of("https://fixna.in"));
        }
        @Bean UserRepository userRepository() { return mock(UserRepository.class); }
        @Bean TenantService tenantService() { return mock(TenantService.class); }
        @Bean CentralAccessService accessService() { return mock(CentralAccessService.class); }
        @Bean SecurityAuditService audit() { return mock(SecurityAuditService.class); }
        @Bean in.fixna.platform.identity.service.CentralSessionExchangeService centralSessionExchangeService() {
            return mock(in.fixna.platform.identity.service.CentralSessionExchangeService.class);
        }
        // Chunk 7: CentralProductContextFilter also resolves the consulting
        // portal ClientPortalMembership scope — inert in these tests (no
        // central principal hits /consulting/portal/**), mock suffices.
        @Bean ClientPortalMembershipRepository clientPortalMembershipRepository() {
            return mock(ClientPortalMembershipRepository.class);
        }
        @Bean JwtService jwtService() { return mock(JwtService.class); }
        @Bean JwtProperties jwtProperties() {
            return new JwtProperties("test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!",
                    Duration.ofMinutes(15), Duration.ofDays(7));
        }
        @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
        @Bean in.fixna.platform.common.config.CorsProperties corsProperties() {
            return new in.fixna.platform.common.config.CorsProperties(java.util.List.of("https://fixna.in"));
        }
    }
}
