package in.fixna.platform.consulting.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import in.fixna.platform.consulting.audit.AuditPublisher;
import in.fixna.platform.consulting.identity.User;
import in.fixna.platform.consulting.identity.UserRepository;
import in.fixna.platform.consulting.client.ClientPortalMembershipRepository;
import in.fixna.platform.consulting.membership.TenantMembership;
import in.fixna.platform.consulting.membership.TenantMembershipRepository;
import in.fixna.platform.consulting.rbac.Role;
import in.fixna.platform.consulting.tenancy.TenantRepository;
import in.fixna.platform.identity.auth.JwtProperties;

/**
 * Session-exchange lazy linking (Phase C bridge) for Consulting staff.
 * Exchange must never mint portal tokens or consult portal memberships.
 */
@ExtendWith(MockitoExtension.class)
class SessionExchangeTest {

    @Mock UserRepository users;
    @Mock TenantRepository tenants;
    @Mock TenantMembershipRepository memberships;
    @Mock ClientPortalMembershipRepository portalMemberships;
    @Mock RefreshTokenRepository refreshTokens;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwt;
    @Mock AuditPublisher audit;

    private final JwtProperties jwtProperties = new JwtProperties(
            "test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!",
            java.time.Duration.ofMinutes(15), java.time.Duration.ofDays(7));

    private AuthService service() {
        return new AuthService(users, tenants, memberships, portalMemberships, refreshTokens,
                passwordEncoder, jwt, jwtProperties, audit);
    }

    private void stubTokenIssue() {
        // Staff exchange must mint a non-portal token: clientId is always null.
        when(jwt.issueAccess(any(UUID.class), any(UUID.class), any(String.class), isNull()))
                .thenReturn("access-token");
        when(jwt.issueRefresh(any(UUID.class), any(UUID.class))).thenReturn("refresh-token");
    }

    @Test
    void firstExchangeProvisionsLinkedWorkspace() {
        when(users.findByEmail("asha@fixna.in")).thenReturn(Optional.empty());
        UUID newUserId = UUID.randomUUID();
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(newUserId);
            return u;
        });
        when(passwordEncoder.encode(any(String.class))).thenReturn("linked-hash");
        when(memberships.findByUserId(newUserId)).thenReturn(List.of());
        when(tenants.save(any(in.fixna.platform.consulting.tenancy.Tenant.class))).thenAnswer(inv -> {
            var t = (in.fixna.platform.consulting.tenancy.Tenant) inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        stubTokenIssue();

        var response = service().exchangeFromCentral("Asha@Fixna.in", "Asha Rao", "Acme Advisory", "ADMIN");

        assertThat(response.role()).isEqualTo(Role.CONSULTANT_ADMIN.name());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("asha@fixna.in");
        verify(audit).publish(any());
    }

    @Test
    void exchangeReusesExistingStaffMembership() {
        User existing = new User();
        existing.setId(UUID.randomUUID());
        existing.setEmail("asha@fixna.in");
        existing.setPasswordHash("preexisting");
        TenantMembership membership = new TenantMembership();
        membership.setId(UUID.randomUUID());
        membership.setTenantId(UUID.randomUUID());
        membership.setUserId(existing.getId());
        membership.setRole(Role.CONSULTANT);
        membership.setCreatedAt(OffsetDateTime.now());
        when(users.findByEmail("asha@fixna.in")).thenReturn(Optional.of(existing));
        when(memberships.findByUserId(existing.getId())).thenReturn(List.of(membership));
        stubTokenIssue();

        var response = service().exchangeFromCentral("asha@fixna.in", "Asha Rao", "Acme Advisory", "OWNER");

        assertThat(response.role()).isEqualTo(Role.CONSULTANT.name());
        assertThat(response.tenantId()).isEqualTo(membership.getTenantId());
        verify(users, never()).save(any(User.class));
        verify(tenants, never()).save(any(in.fixna.platform.consulting.tenancy.Tenant.class));
    }

    @Test
    void centralRoleMappingNeverGrantsPortalRoles() {
        assertThat(AuthService.mapCentralRole("OWNER")).isEqualTo(Role.CONSULTANT_ADMIN);
        assertThat(AuthService.mapCentralRole("ADMIN")).isEqualTo(Role.CONSULTANT_ADMIN);
        assertThat(AuthService.mapCentralRole("MANAGER")).isEqualTo(Role.CONSULTANT);
        assertThat(AuthService.mapCentralRole("MEMBER")).isEqualTo(Role.CONSULTANT);
        assertThat(AuthService.mapCentralRole("VIEWER")).isEqualTo(Role.INTERNAL_TEAM);
        assertThat(AuthService.mapCentralRole(null)).isEqualTo(Role.CONSULTANT);
        assertThat(AuthService.mapCentralRole("CLIENT_ADMIN")).isEqualTo(Role.CONSULTANT);
    }
}
