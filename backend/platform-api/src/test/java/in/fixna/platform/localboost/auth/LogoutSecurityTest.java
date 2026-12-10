package in.fixna.platform.localboost.auth;

import java.util.Optional;
import java.util.UUID;

import in.fixna.platform.common.config.SecurityConfig;
import in.fixna.platform.common.web.*;
import in.fixna.platform.identity.auth.JwtAuthenticationFilter;
import in.fixna.platform.identity.auth.JwtProperties;
import in.fixna.platform.identity.auth.JwtService;
import in.fixna.platform.common.config.CorsProperties;
import in.fixna.platform.identity.session.CookieCsrfFilter;
import in.fixna.platform.identity.session.FixnaSessionCookieService;
import in.fixna.platform.identity.session.SessionAuthenticationFilter;
import in.fixna.platform.identity.session.SessionProperties;
import in.fixna.platform.identity.session.SessionService;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.service.CentralSessionExchangeService;
import in.fixna.platform.localboost.common.web.RateLimitFilter;
import in.fixna.platform.localboost.common.web.RequestLoggingFilter;
import in.fixna.platform.tenant.MembershipRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Real MVC/security chain without a database; only authentication services
 * are mocked. Consolidated wiring (spec section 8): the single shared
 * {@code JwtAuthenticationFilter} delegates tenant tokens to the real
 * {@link LocalBoostTenantTokenAuthenticator} (mocked module JwtService +
 * MembershipLookup) — identical fail-closed semantics to the standalone
 * chain (401 invalid/missing, 403 revoked membership).
 */
@TestPropertySource(properties = {"fixna.security.jwt.secret=test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!"})
class LogoutSecurityTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private AuthService auth;
    private in.fixna.platform.localboost.auth.JwtService jwt;
    private MembershipLookup memberships;
    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        System.setProperty("fixna.security.jwt.secret", "test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!");
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context)).build();
        auth = context.getBean(AuthService.class);
        jwt = context.getBean(in.fixna.platform.localboost.auth.JwtService.class);
        memberships = context.getBean(MembershipLookup.class);
        var identityJwt = context.getBean(JwtService.class);
        when(identityJwt.isValid(org.mockito.ArgumentMatchers.anyString())).thenReturn(true);
        when(identityJwt.isValid("invalid")).thenReturn(false);
        when(identityJwt.userIdOf(org.mockito.ArgumentMatchers.anyString())).thenReturn(userId);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void logoutUsesVerifiedIdentity() throws Exception {
        when(jwt.verify("test-access", "access"))
                .thenReturn(new in.fixna.platform.localboost.auth.JwtService.VerifiedToken(userId, tenantId, "TENANT_OWNER"));
        when(memberships.roleFor(tenantId, userId)).thenReturn(Optional.of(MembershipRole.TENANT_OWNER));
        mvc.perform(post("/api/v1/localboost/auth/logout").header("Authorization", "Bearer test-access"))
                .andExpect(status().isNoContent());
        verify(auth).logout(userId, tenantId);
    }

    @Test
    void missingTokenReturnsUnauthorizedWithoutCallingService() throws Exception {
        mvc.perform(post("/api/v1/localboost/auth/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("code").value("UNAUTHORIZED"));
        verifyNoInteractions(auth, jwt, memberships);
    }

    @Test
    void invalidTokenReturnsUnauthorizedWithoutCallingService() throws Exception {
        when(jwt.verify("invalid", "access")).thenThrow(new InvalidTokenException("Invalid token"));
        mvc.perform(post("/api/v1/localboost/auth/logout").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(auth, memberships);
    }

    @Test
    void revokedMembershipCannotLogout() throws Exception {
        when(jwt.verify("test-access", "access"))
                .thenReturn(new in.fixna.platform.localboost.auth.JwtService.VerifiedToken(userId, tenantId, "TENANT_OWNER"));
        when(memberships.roleFor(tenantId, userId)).thenReturn(Optional.empty());
        mvc.perform(post("/api/v1/localboost/auth/logout").header("Authorization", "Bearer test-access"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(auth);
    }

    @Test
    void publicAuthEndpointsStillReachValidationWithoutAccessToken() throws Exception {
        for (String endpoint : new String[] {"register", "login", "refresh"}) {
            mvc.perform(post("/api/v1/localboost/auth/" + endpoint).contentType("application/json").content("{}"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(jwt, memberships);
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @TestPropertySource(properties = {"fixna.security.jwt.secret=test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!"})
    @Import({SecurityConfig.class, AuthController.class, JwtAuthenticationFilter.class,
            RequestIdFilter.class, RequestLoggingFilter.class, SecurityHeadersFilter.class,
            RateLimitFilter.class, ApiAuthenticationEntryPoint.class, ApiAccessDeniedHandler.class,
            LocalBoostTenantTokenAuthenticator.class,
            // Central SSO filters required by the shared SecurityConfig since
            // the central-session work (no cookie in these tests → inert).
            SessionAuthenticationFilter.class, CookieCsrfFilter.class})
    static class TestConfig {
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean in.fixna.platform.localboost.auth.JwtService jwtService() {
            return mock(in.fixna.platform.localboost.auth.JwtService.class);
        }
        @Bean JwtService identityJwtService() { return mock(JwtService.class); }
        @Bean MembershipLookup membershipLookup() { return mock(MembershipLookup.class); }
        @Bean CentralSessionExchangeService centralSessionExchangeService() {
            return mock(CentralSessionExchangeService.class);
        }
        @Bean CurrentUserResolver currentUserResolver() { return new CurrentUserResolver(); }
        @Bean
        JwtProperties jwtProperties() {
            return new JwtProperties("test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!",
                    java.time.Duration.ofMinutes(15), java.time.Duration.ofDays(7));
        }
        @Bean org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
            return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        }
        @Bean SessionService sessionService() { return mock(SessionService.class); }
        @Bean FixnaSessionCookieService fixnaSessionCookieService() {
            // Inline instance: SecurityConfig's @EnableConfigurationProperties
            // already registers the binder SessionProperties bean.
            return new FixnaSessionCookieService(new SessionProperties(
                    "FIXNA_SESSION", ".fixna.in", true, true, "Lax",
                    java.time.Duration.ofMinutes(30), java.time.Duration.ofHours(24), 10,
                    java.time.Duration.ofMinutes(15)));
        }
        @Bean CorsProperties corsProperties() {
            return new CorsProperties(java.util.List.of("https://fixna.in"));
        }
    }
}
