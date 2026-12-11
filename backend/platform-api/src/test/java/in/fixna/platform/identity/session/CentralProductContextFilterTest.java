package in.fixna.platform.identity.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.consulting.client.ClientPortalMembership;
import in.fixna.platform.consulting.client.ClientPortalMembershipRepository;
import in.fixna.platform.identity.service.CentralSessionExchangeService;
import in.fixna.platform.tenant.MembershipRole;

/**
 * Fully-central product context (CENTRAL_AUTH_PROGRESS.md Chunk 1): a central
 * principal gains a populated module TenantContext only via a successful
 * entitlement resolution; failures fail closed with the standard envelope.
 */
class CentralProductContextFilterTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private CentralSessionExchangeService exchange;
    private ClientPortalMembershipRepository portalMemberships;
    private CentralProductContextFilter filter;

    @BeforeEach
    void setUp() {
        exchange = mock(CentralSessionExchangeService.class);
        portalMemberships = mock(ClientPortalMembershipRepository.class);
        filter = new CentralProductContextFilter(exchange, portalMemberships);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        CentralProductContextFilter.clearAllContexts();
    }

    private void asCentralUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId.toString(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    private CentralSessionExchangeService.ExchangeContext ctx(String productCode, String highestRole) {
        return new CentralSessionExchangeService.ExchangeContext(
                userId, "owner@example.com", "Owner", tenantId, "Acme", productCode, highestRole);
    }

    @Test
    void centralPrincipalPopulatesLocalBoostContextWithCentralIds() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("LOCALBOOST"), eq(null)))
                .thenReturn(ctx("LOCALBOOST", "ADMIN"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/localboost/businesses");
        AtomicReference<UUID> seenTenant = new AtomicReference<>();
        AtomicReference<MembershipRole> seenRole = new AtomicReference<>();
        FilterChain chain = (req, res) -> {
            seenTenant.set(in.fixna.platform.common.tenant.TenantContext.requireTenantId());
            seenRole.set(in.fixna.platform.common.tenant.TenantContext.currentRole());
        };
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(seenTenant.get()).isEqualTo(tenantId);
        assertThat(seenRole.get()).isEqualTo(MembershipRole.TENANT_ADMIN);
    }

    @Test
    void noEntitlementFailsClosed403AndChainNotInvoked() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("HOSPITALITY"), eq(null)))
                .thenThrow(new FixnaException("PRODUCT_ACCESS_REQUIRED", HttpStatus.FORBIDDEN, "no access"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/hospitality/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("PRODUCT_ACCESS_REQUIRED");
    }
    @Test
    void nonCentralPrincipalPassesThroughUntouched() throws Exception {
        // Chunk 8: no module principal type exists anymore; any non-UUID-string
        // principal is not a central principal and must not resolve an entitlement.
        Object principal = new Object();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/localboost/businesses");
        AtomicBoolean invoked = new AtomicBoolean(false);
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> invoked.set(true));
        assertThat(invoked.get()).isTrue();
        verify(exchange, never()).resolve(any(), any(), any());
    }

    @Test
    void anonymousPassesThroughUntouched() throws Exception {
        SecurityContextHolder.clearContext();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/website-audit/website-audits");
        AtomicBoolean invoked = new AtomicBoolean(false);
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> invoked.set(true));
        assertThat(invoked.get()).isTrue();
        verify(exchange, never()).resolve(any(), any(), any());
    }

    @Test
    void tenantHintHeaderForwardedAndMalformedHintIgnored() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(tenantId)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/clients");
        request.addHeader(CentralProductContextFilter.TENANT_ID_HEADER, tenantId.toString());
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        MockHttpServletRequest bad = new MockHttpServletRequest("GET", "/api/v1/consulting/clients");
        bad.addHeader(CentralProductContextFilter.TENANT_ID_HEADER, "not-a-uuid");
        assertThat(CentralProductContextFilter.tenantHint(bad)).isNull();
    }

    @Test
    void excludedAndNonProductPathsSkipResolution() {
        assertThat(CentralProductContextFilter.productCodeFor("/api/v1/consulting/public/site")).isEqualTo("CONSULTING");
        assertThat(CentralProductContextFilter.isExcluded("/api/v1/consulting/public/site")).isTrue();
        assertThat(CentralProductContextFilter.isExcluded("/api/v1/localboost/billing/webhooks/razorpay")).isTrue();
        assertThat(CentralProductContextFilter.isExcluded("/api/v1/localboost/businesses")).isFalse();
        assertThat(CentralProductContextFilter.productCodeFor("/api/v1/platform/auth/me")).isNull();
        assertThat(CentralProductContextFilter.productCodeFor("/api/v1/localboostx/businesses")).isNull();
    }

    @Test
    void roleMappingIsLeastPrivilegeAndNeverPortal() {
        assertThat(CentralProductContextFilter.mapMembershipRole("OWNER")).isEqualTo(MembershipRole.TENANT_OWNER);
        assertThat(CentralProductContextFilter.mapMembershipRole(" manager ")).isEqualTo(MembershipRole.TENANT_MARKETING_MANAGER);
        assertThat(CentralProductContextFilter.mapMembershipRole("VIEWER")).isEqualTo(MembershipRole.TENANT_VIEWER);
        assertThat(CentralProductContextFilter.mapMembershipRole(null)).isEqualTo(MembershipRole.TENANT_VIEWER);
        assertThat(CentralProductContextFilter.mapConsultingRole("OWNER"))
                .isEqualTo(in.fixna.platform.consulting.rbac.Role.CONSULTANT_ADMIN);
        assertThat(CentralProductContextFilter.mapConsultingRole("MEMBER"))
                .isEqualTo(in.fixna.platform.consulting.rbac.Role.CONSULTANT);
        assertThat(CentralProductContextFilter.mapConsultingRole("VIEWER"))
                .isEqualTo(in.fixna.platform.consulting.rbac.Role.INTERNAL_TEAM);
    }

    @Test
    void contextsClearedAfterDelegateRuns() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("INVOICE_ASSISTANT"), eq(null)))
                .thenReturn(ctx("INVOICE_ASSISTANT", "MEMBER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/invoice-assistant/invoices");
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });
        assertThatThrownByContextCleared();
    }

    private void assertThatThrownByContextCleared() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> in.fixna.platform.invoiceassistant.config.TenantContext.requireTenantId())
                .isInstanceOf(FixnaException.class);
    }

    // --- Consulting portal scope (CENTRAL_AUTH_PROGRESS.md Chunk 7) -----------

    private ClientPortalMembership portalMembership(UUID clientId, in.fixna.platform.consulting.rbac.Role role) {
        ClientPortalMembership m = new ClientPortalMembership();
        m.setId(UUID.randomUUID());
        m.setTenantId(tenantId);
        m.setClientId(clientId);
        m.setUserId(userId);
        m.setRole(role);
        return m;
    }

    @Test
    void consultingPortalPopulatesClientScopeFromMembership() throws Exception {
        asCentralUser();
        UUID clientId = UUID.randomUUID();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(null)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        when(portalMemberships.findByClientIdAndUserIdAndTenantId(clientId, userId, tenantId))
                .thenReturn(java.util.Optional.of(
                        portalMembership(clientId, in.fixna.platform.consulting.rbac.Role.CLIENT_ADMIN)));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/portal/me");
        request.addHeader(CentralProductContextFilter.CLIENT_ID_HEADER, clientId.toString());
        AtomicReference<UUID> seenClient = new AtomicReference<>();
        AtomicReference<in.fixna.platform.consulting.rbac.Role> seenRole = new AtomicReference<>();
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            seenClient.set(in.fixna.platform.consulting.tenancy.TenantContext.requireClientId());
            seenRole.set(in.fixna.platform.consulting.tenancy.TenantContext.currentRole());
        });
        assertThat(seenClient.get()).isEqualTo(clientId);
        assertThat(seenRole.get()).isEqualTo(in.fixna.platform.consulting.rbac.Role.CLIENT_ADMIN);
    }

    @Test
    void consultingPortalWithoutHintFailsClosed403() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(null)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/portal/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("CLIENT_SCOPE_MISSING");
    }

    @Test
    void consultingPortalWithoutMembershipFailsClosed403() throws Exception {
        asCentralUser();
        UUID clientId = UUID.randomUUID();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(null)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        when(portalMemberships.findByClientIdAndUserIdAndTenantId(clientId, userId, tenantId))
                .thenReturn(java.util.Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/portal/me");
        request.addHeader(CentralProductContextFilter.CLIENT_ID_HEADER, clientId.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("NO_PORTAL_MEMBERSHIP");
    }

    @Test
    void consultingPortalMalformedHintBehavesAsMissing() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(null)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/portal/me");
        request.addHeader(CentralProductContextFilter.CLIENT_ID_HEADER, "not-a-uuid");
        assertThat(CentralProductContextFilter.clientHint(request)).isNull();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);
        verify(chain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("CLIENT_SCOPE_MISSING");
    }

    @Test
    void consultingStaffPathIsUnaffectedByPortalScope() throws Exception {
        asCentralUser();
        when(exchange.resolve(eq(userId), eq("CONSULTING"), eq(null)))
                .thenReturn(ctx("CONSULTING", "OWNER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/consulting/clients");
        AtomicReference<in.fixna.platform.consulting.rbac.Role> seenRole = new AtomicReference<>();
        AtomicBoolean invoked = new AtomicBoolean(false);
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            invoked.set(true);
            seenRole.set(in.fixna.platform.consulting.tenancy.TenantContext.currentRole());
        });
        assertThat(invoked.get()).isTrue();
        assertThat(seenRole.get()).isEqualTo(in.fixna.platform.consulting.rbac.Role.CONSULTANT_ADMIN);
        assertThat(CentralProductContextFilter.isConsultingPortal("/api/v1/consulting/portal/me")).isTrue();
        assertThat(CentralProductContextFilter.isConsultingPortal("/api/v1/consulting/clients")).isFalse();
        assertThat(CentralProductContextFilter.isConsultingPortal("/api/v1/consulting/portal")).isFalse();
    }
}
