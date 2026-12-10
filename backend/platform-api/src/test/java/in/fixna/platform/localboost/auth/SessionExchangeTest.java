package in.fixna.platform.localboost.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.auth.JwtProperties;
import in.fixna.platform.localboost.common.audit.AuditPublisher;
import in.fixna.platform.localboost.tenant.Tenant;
import in.fixna.platform.localboost.tenant.TenantMembership;
import in.fixna.platform.localboost.tenant.TenantMembershipRepository;
import in.fixna.platform.localboost.tenant.TenantRepository;
import in.fixna.platform.localboost.user.User;
import in.fixna.platform.localboost.user.UserRepository;
import in.fixna.platform.tenant.MembershipRole;

/**
 * Session-exchange lazy linking (Phase C bridge): first exchange provisions
 * user + tenant + membership; later exchanges reuse the linked rows. Module
 * password login is never consulted.
 */
@ExtendWith(MockitoExtension.class)
class SessionExchangeTest {

    @Mock UserRepository users;
    @Mock TenantRepository tenants;
    @Mock TenantMembershipRepository memberships;
    @Mock RefreshTokenRepository refreshTokens;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwt;
    @Mock AuditPublisher audit;

    private final JwtProperties jwtProperties = new JwtProperties(
            "test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!",
            java.time.Duration.ofMinutes(15), java.time.Duration.ofDays(7));

    private AuthService service() {
        return new AuthService(users, tenants, memberships, refreshTokens, passwordEncoder, jwt, jwtProperties, audit);
    }

    private void stubTokenIssue() {
        when(jwt.issueAccess(any(UUID.class), any(UUID.class), any(String.class))).thenReturn("access-token");
        when(jwt.issueRefresh(any(UUID.class), any(UUID.class))).thenReturn("refresh-token");
    }

    @Test
    void firstExchangeProvisionsLinkedUserTenantAndMembership() {
        when(users.findByEmail("asha@fixna.in")).thenReturn(Optional.empty());
        UUID newUserId = UUID.randomUUID();
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(newUserId);
            return u;
        });
        when(passwordEncoder.encode(any(String.class))).thenReturn("linked-hash");
        when(memberships.findByUserId(newUserId)).thenReturn(List.of());
        when(tenants.save(any(Tenant.class))).thenAnswer(inv -> {
            Tenant t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        stubTokenIssue();

        var response = service().exchangeFromCentral("Asha@Fixna.in", "Asha Rao", "Acme Studio", "OWNER");

        assertThat(response.role()).isEqualTo(MembershipRole.TENANT_OWNER.name());
        assertThat(response.tokenType()).isEqualTo("Bearer");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("asha@fixna.in");
        assertThat(captor.getValue().getFirstName()).isEqualTo("Asha");
        assertThat(captor.getValue().getLastName()).isEqualTo("Rao");
        verify(passwordEncoder).encode(any(String.class));
        verify(audit).publish(any());
    }

    @Test
    void laterExchangeReusesExistingMembership() {
        User existing = new User();
        existing.setId(UUID.randomUUID());
        existing.setEmail("asha@fixna.in");
        existing.setPasswordHash("preexisting");
        TenantMembership membership = new TenantMembership();
        membership.setId(UUID.randomUUID());
        membership.setTenantId(UUID.randomUUID());
        membership.setUserId(existing.getId());
        membership.setRole(MembershipRole.TENANT_ADMIN);
        membership.setCreatedAt(OffsetDateTime.now());
        when(users.findByEmail("asha@fixna.in")).thenReturn(Optional.of(existing));
        when(memberships.findByUserId(existing.getId())).thenReturn(List.of(membership));
        stubTokenIssue();

        var response = service().exchangeFromCentral("asha@fixna.in", "Asha Rao", "Acme Studio", "VIEWER");

        assertThat(response.role()).isEqualTo(MembershipRole.TENANT_ADMIN.name());
        assertThat(response.tenantId()).isEqualTo(membership.getTenantId());
        verify(users, never()).save(any(User.class));
        verify(tenants, never()).save(any(Tenant.class));
    }

    @Test
    void centralRoleMappingIsLeastPrivilege() {
        assertThat(AuthService.mapCentralRole("OWNER")).isEqualTo(MembershipRole.TENANT_OWNER);
        assertThat(AuthService.mapCentralRole("ADMIN")).isEqualTo(MembershipRole.TENANT_ADMIN);
        assertThat(AuthService.mapCentralRole("MANAGER")).isEqualTo(MembershipRole.TENANT_MARKETING_USER);
        assertThat(AuthService.mapCentralRole("VIEWER")).isEqualTo(MembershipRole.TENANT_VIEWER);
        assertThat(AuthService.mapCentralRole(null)).isEqualTo(MembershipRole.TENANT_MARKETING_USER);
        assertThatThrownByRoleMapping();
    }

    private void assertThatThrownByRoleMapping() {
        // Guard: unknown roles must never escalate to owner/admin.
        assertThat(AuthService.mapCentralRole("PLATFORM_ADMIN"))
                .isEqualTo(MembershipRole.TENANT_MARKETING_USER);
    }
}
