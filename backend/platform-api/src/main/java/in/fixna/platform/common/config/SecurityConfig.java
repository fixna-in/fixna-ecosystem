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
import in.fixna.platform.identity.session.CookieCsrfFilter;
import in.fixna.platform.identity.session.SessionAuthenticationFilter;
import in.fixna.platform.identity.session.SessionProperties;

/**
 * The single security filter chain for the consolidated platform-api.
 *
 * <p>Replaces the per-API SecurityConfig beans. Public surface is kept to
 * identity signup/login, contact submission, and health/docs (documented in
 * {@code PLATFORM_API_ARCHITECTURE.md}); everything under {@code /api/v1/**}
 * otherwise requires authentication. Product modules still enforce their own
 * tenant/RBAC rules — authentication here never implies product access.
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
            SessionAuthenticationFilter sessionFilter,
            CookieCsrfFilter csrfFilter,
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
                // Central cookie SSO: consulted only when no Bearer token
                // authenticated (Bearer always wins — existing clients keep
                // working). CSRF Origin check then guards cookie mutations.
                .addFilterAfter(sessionFilter, JwtAuthenticationFilter.class)
                .addFilterAfter(csrfFilter, SessionAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                // Shared platform identity (corporate site)
                                "/api/v1/platform/auth/signup",
                                "/api/v1/platform/auth/platform/login",
                                // Central SSO entry points (session-minting)
                                "/api/v1/platform/auth/login",
                                "/api/v1/platform/auth/google",
                                // Per-module public auth surface (register/login/refresh)
                                "/api/v1/localboost/auth/register",
                                "/api/v1/localboost/auth/login",
                                "/api/v1/localboost/auth/refresh",
                                "/api/v1/consulting/auth/register",
                                "/api/v1/consulting/auth/login",
                                "/api/v1/consulting/auth/refresh",
                                "/api/v1/consulting/portal/auth/login",
                                "/api/v1/hospitality/auth/register",
                                "/api/v1/hospitality/auth/login",
                                "/api/v1/hospitality/auth/refresh",
                                "/api/v1/website-audit/auth/register",
                                "/api/v1/website-audit/auth/login",
                                "/api/v1/website-audit/auth/refresh",
                                "/api/v1/invoice-assistant/auth/register",
                                "/api/v1/invoice-assistant/auth/login",
                                "/api/v1/invoice-assistant/auth/refresh",
                                // Unauthenticated public surfaces
                                "/api/v1/consulting/public/**",
                                "/api/v1/contact",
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
