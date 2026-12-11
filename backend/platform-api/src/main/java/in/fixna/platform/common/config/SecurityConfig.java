package in.fixna.platform.common.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;

import in.fixna.platform.common.web.ApiAccessDeniedHandler;
import in.fixna.platform.common.web.ApiAuthenticationEntryPoint;
import in.fixna.platform.common.web.RequestIdFilter;
import in.fixna.platform.common.web.SecurityHeadersFilter;
import in.fixna.platform.identity.auth.JwtAuthenticationFilter;
import in.fixna.platform.identity.auth.JwtProperties;
import in.fixna.platform.identity.session.CentralAuthRateLimitFilter;
import in.fixna.platform.identity.session.CentralProductContextFilter;
import in.fixna.platform.identity.session.CookieCsrfFilter;
import in.fixna.platform.identity.session.SessionAuthenticationFilter;
import in.fixna.platform.identity.session.SessionProperties;

/**
 * The single security filter chain for the consolidated platform-api.
 *
 * <p>Replaces the per-API SecurityConfig beans. Public surface is kept to
 * identity signup/login and health/docs (documented in
 * {@code PLATFORM_API_ARCHITECTURE.md}); everything under {@code /api/v1/**}
 * otherwise requires authentication. That includes contact submission
 * ({@code POST /api/v1/contact}): only users with an active central session
 * may submit an enquiry — the corporate site gates its UI the same way, and
 * this rule is the server-side enforcement. Product modules still enforce
 * their own tenant/RBAC rules — authentication here never implies product
 * access.
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, SessionProperties.class})
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RequestIdFilter requestIdFilter,
            SecurityHeadersFilter securityHeadersFilter,
            JwtAuthenticationFilter jwtFilter,
            CentralAuthRateLimitFilter centralAuthRateLimitFilter,
            SessionAuthenticationFilter sessionFilter,
            CookieCsrfFilter csrfFilter,
            CentralProductContextFilter productContextFilter,
            ApiAuthenticationEntryPoint entryPoint,
            ApiAccessDeniedHandler deniedHandler) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler))
                .addFilterBefore(requestIdFilter, SecurityContextHolderFilter.class)
                .addFilterBefore(securityHeadersFilter, RequestIdFilter.class)
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                // Brute-force guard for the central credential surface
                // (/api/v1/platform/auth/**); replaces the deleted per-module
                // hospitality auth rate limiter (Chunk 2). Must be added AFTER
                // JwtAuthenticationFilter is registered (addFilterBefore needs
                // a registered anchor order); lands directly before it.
                .addFilterBefore(centralAuthRateLimitFilter, JwtAuthenticationFilter.class)
                // Central cookie SSO: consulted only when no Bearer token
                // authenticated (Bearer always wins — existing clients keep
                // working). CSRF Origin check then guards cookie mutations.
                .addFilterAfter(sessionFilter, JwtAuthenticationFilter.class)
                .addFilterAfter(csrfFilter, SessionAuthenticationFilter.class)
                // Fully-central product authorization (after CSRF): a central
                // principal on /api/v1/{module}/** gets its module TenantContext
                // populated from the central entitlement (CENTRAL_AUTH_PROGRESS.md).
                .addFilterAfter(productContextFilter, CookieCsrfFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                // Shared platform identity (corporate site)
                                "/api/v1/platform/auth/signup",
                                "/api/v1/platform/auth/platform/login",
                                // Central SSO entry points (session-minting)
                                "/api/v1/platform/auth/login",
                                "/api/v1/platform/auth/google",
                                // Fully-central (Chunks 2–7): every product
                                // auth surface (incl. the consulting portal
                                // credential flow) is deleted, so no product
                                // /auth/** permitAll exists anymore — enforced
                                // by PublicEndpointComplianceTest. Login is
                                // central-only via /api/v1/platform/auth/**.

                                // Unauthenticated public surfaces
                                "/api/v1/consulting/public/**",
                                // NOTE: /api/v1/contact is intentionally NOT
                                // public — contact submissions require an
                                // active central session (logged-in-only gate,
                                // enforced here + in the corporate-site BFF).
                                // It falls through to the authenticated
                                // /api/v1/** matcher below.
                                // Product discovery (registry display fields only;
                                // the /{code}/access sub-resource stays authenticated)
                                "/api/v1/platform/products",
                                "/api/v1/platform/products/*",
                                // Razorpay webhook: no JWT; signature-verified in controller.
                                // Update the Razorpay dashboard webhook URL to this path.
                                "/api/v1/localboost/billing/webhooks/**",
                                "/api/v1/health/**",
                                "/actuator/health",
                                "/actuator/info",
                                "/v3/api-docs/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**")
                        .permitAll()
                        .requestMatchers("/api/v1/**")
                        .authenticated()
                        .anyRequest()
                        .denyAll());
        return http.build();
    }
}
