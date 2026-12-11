package in.fixna.platform.identity.session;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.ApiError;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.common.web.RequestIdFilter;
import in.fixna.platform.consulting.client.ClientPortalMembershipRepository;
import in.fixna.platform.consulting.rbac.Role;
import in.fixna.platform.identity.service.CentralSessionExchangeService;
import in.fixna.platform.tenant.MembershipRole;
import lombok.RequiredArgsConstructor;

/**
 * Fully-central product authorization (CENTRAL_AUTH_PROGRESS.md, Option 2).
 *
 * <p>Runs after {@link CookieCsrfFilter}. When the request was authenticated
 * centrally (FIXNA_SESSION cookie or central Bearer — principal is the central
 * user-id string) and targets a product module ({@code /api/v1/{module}/**}),
 * this filter resolves the caller's central tenant + product entitlement +
 * highest role server-side via {@link CentralSessionExchangeService} and
 * populates that module's {@code TenantContext} with CENTRAL tenant/user ids
 * and the role mapped into the module vocabulary. Fail-closed: a central
 * principal without an effective entitlement gets 403
 * {@code PRODUCT_ACCESS_REQUIRED} and the chain stops here.
 *
 * <p>Non-central principals (any non-UUID-string principal) and anonymous
 * requests pass through untouched — 401 handling stays with the entry point.
 * (Since Chunk 8 there is exactly one principal shape: the central user-id
 * string, from cookie or Bearer alike.) The optional
 * {@code X-Fixna-Tenant-Id} header is only a hint: it is re-validated against
 * ACTIVE central memberships inside the exchange service, never trusted.
 *
 * <p>Consulting client-portal scope (CENTRAL_AUTH_PROGRESS.md Chunk 7):
 * requests under {@code /api/v1/consulting/portal/**} additionally require the
 * optional {@code X-Fixna-Client-Id} hint to resolve to an ACTIVE
 * {@code ClientPortalMembership} for the caller in the resolved central
 * tenant — fail-closed 403 when the hint is absent
 * ({@code CLIENT_SCOPE_MISSING}) or does not match a membership
 * ({@code NO_PORTAL_MEMBERSHIP}). The portal role ({@code CLIENT_ADMIN} /
 * {@code CLIENT_USER}) comes from that membership, never from the central
 * entitlement role and never from client input; {@code clientId} semantics
 * ({@code TenantContext.requireClientId()}) are preserved exactly.
 */
@Component
@RequiredArgsConstructor
public class CentralProductContextFilter extends OncePerRequestFilter {

    public static final String TENANT_ID_HEADER = "X-Fixna-Tenant-Id";

    /** Consulting portal scope hint (Chunk 7; re-validated, never trusted). */
    public static final String CLIENT_ID_HEADER = "X-Fixna-Client-Id";

    static final String CONSULTING_PORTAL_PREFIX = "/api/v1/consulting/portal/";

    /** URL prefix (without trailing slash) -> seeded central product_code. */
    static final Map<String, String> PREFIX_TO_PRODUCT = Map.of(
            "/api/v1/localboost", "LOCALBOOST",
            "/api/v1/consulting", "CONSULTING",
            "/api/v1/hospitality", "HOSPITALITY",
            "/api/v1/website-audit", "WEBSITE_AUDIT",
            "/api/v1/invoice-assistant", "INVOICE_ASSISTANT");

    /** Public sub-surfaces that must not require a product entitlement. */
    static final Map<String, String> EXCLUDED_PREFIXES = Map.of(
            "/api/v1/consulting", "/public/",
            "/api/v1/localboost", "/billing/webhooks/");

    private final CentralSessionExchangeService sessionExchange;
    private final ClientPortalMembershipRepository portalMemberships;
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return productCodeFor(path) == null || isExcluded(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            UUID centralUserId = centralUserId();
            if (centralUserId == null) {
                // Anonymous (401 via entry point) or non-central principal.
                chain.doFilter(request, response);
                return;
            }
            String productCode = productCodeFor(request.getRequestURI());
            CentralSessionExchangeService.ExchangeContext ctx =
                    sessionExchange.resolve(centralUserId, productCode, tenantHint(request));
            if ("CONSULTING".equals(productCode) && isConsultingPortal(request.getRequestURI())) {
                populateConsultingPortal(ctx, clientHint(request));
            } else {
                populate(productCode, ctx);
            }
            chain.doFilter(request, response);
        } catch (FixnaException ex) {
            // Filter-phase exceptions are invisible to @RestControllerAdvice;
            // render the standard envelope directly (same pattern as
            // JwtAuthenticationFilter / CookieCsrfFilter).
            response.setStatus(ex.getStatus().value());
            response.setContentType("application/json");
            mapper.writeValue(response.getOutputStream(), new ApiError(
                    java.time.OffsetDateTime.now(),
                    ex.getStatus().value(),
                    ex.getCode(),
                    ex.getMessage(),
                    request.getRequestURI(),
                    MDC.get(RequestIdFilter.REQUEST_ID_ATTRIBUTE)));
        } finally {
            clearAllContexts();
        }
    }
    /** Central user id when the principal is the central string principal; else null. */
    static UUID centralUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        if (auth.getPrincipal() instanceof String text) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    static UUID tenantHint(HttpServletRequest request) {
        return uuidHint(request.getHeader(TENANT_ID_HEADER));
    }

    static UUID clientHint(HttpServletRequest request) {
        return uuidHint(request.getHeader(CLIENT_ID_HEADER));
    }

    private static UUID uuidHint(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ignored) {
            // Malformed hint behaves as absent; server-side re-validation
            // remains the authority either way.
            return null;
        }
    }

    static boolean isConsultingPortal(String path) {
        return path != null && path.startsWith(CONSULTING_PORTAL_PREFIX);
    }

    /**
     * Consulting portal scope (Chunk 7): the central entitlement resolved
     * above is necessary but not sufficient — the caller must additionally
     * hold a {@code ClientPortalMembership} for the hinted client in the
     * resolved central tenant. The portal role comes from that membership.
     */
    void populateConsultingPortal(CentralSessionExchangeService.ExchangeContext ctx, UUID clientIdHint) {
        if (clientIdHint == null) {
            throw new FixnaException("CLIENT_SCOPE_MISSING", HttpStatus.FORBIDDEN,
                    "Client portal scope is required for this request");
        }
        Role portalRole = portalMemberships
                .findByClientIdAndUserIdAndTenantId(clientIdHint, ctx.centralUserId(), ctx.centralTenantId())
                .map(m -> m.getRole())
                .orElseThrow(() -> new FixnaException("NO_PORTAL_MEMBERSHIP",
                        HttpStatus.FORBIDDEN,
                        "User is not a member of this client portal"));
        in.fixna.platform.consulting.tenancy.TenantContext.set(
                ctx.centralTenantId(), ctx.centralUserId(), portalRole, clientIdHint);
    }

    static String productCodeFor(String path) {
        if (path == null) {
            return null;
        }
        for (Map.Entry<String, String> e : PREFIX_TO_PRODUCT.entrySet()) {
            if (path.equals(e.getKey()) || path.startsWith(e.getKey() + "/")) {
                return e.getValue();
            }
        }
        return null;
    }

    static boolean isExcluded(String path) {
        for (Map.Entry<String, String> e : EXCLUDED_PREFIXES.entrySet()) {
            if (path.startsWith(e.getKey() + e.getValue())) {
                return true;
            }
        }
        return false;
    }

    /** Populate the target module's TenantContext with CENTRAL ids + mapped role. */
    static void populate(String productCode, CentralSessionExchangeService.ExchangeContext ctx) {
        UUID tenantId = ctx.centralTenantId();
        UUID userId = ctx.centralUserId();
        switch (productCode) {
            case "LOCALBOOST" -> TenantContext.set(tenantId, userId, mapMembershipRole(ctx.highestRole()));
            case "HOSPITALITY" -> in.fixna.platform.hospitality.tenant.TenantContext
                    .set(tenantId, userId, mapMembershipRole(ctx.highestRole()));
            case "CONSULTING" -> in.fixna.platform.consulting.tenancy.TenantContext
                    .set(tenantId, userId, mapConsultingRole(ctx.highestRole()));
            case "INVOICE_ASSISTANT" -> in.fixna.platform.invoiceassistant.config.TenantContext
                    .set(tenantId, userId);
            case "WEBSITE_AUDIT" -> in.fixna.platform.websiteaudit.config.TenantContext
                    .set(tenantId, userId);
            default -> {
                // Unknown product code: leave contexts empty (fail-closed downstream).
            }
        }
    }

    static MembershipRole mapMembershipRole(String centralHighestRole) {
        String role = centralHighestRole == null ? "" : centralHighestRole.trim().toUpperCase(Locale.ROOT);
        return switch (role) {
            case "OWNER" -> MembershipRole.TENANT_OWNER;
            case "ADMIN" -> MembershipRole.TENANT_ADMIN;
            case "MANAGER" -> MembershipRole.TENANT_MARKETING_MANAGER;
            case "MEMBER" -> MembershipRole.TENANT_MARKETING_USER;
            default -> MembershipRole.TENANT_VIEWER;
        };
    }

    static Role mapConsultingRole(String centralHighestRole) {
        String role = centralHighestRole == null ? "" : centralHighestRole.trim().toUpperCase(Locale.ROOT);
        return switch (role) {
            case "OWNER", "ADMIN" -> Role.CONSULTANT_ADMIN;
            case "MANAGER", "MEMBER" -> Role.CONSULTANT;
            default -> Role.INTERNAL_TEAM;
        };
    }

    static void clearAllContexts() {
        TenantContext.clear();
        in.fixna.platform.hospitality.tenant.TenantContext.clear();
        in.fixna.platform.consulting.tenancy.TenantContext.clear();
        in.fixna.platform.invoiceassistant.config.TenantContext.clear();
        in.fixna.platform.websiteaudit.config.TenantContext.clear();
    }
}
