package in.fixna.platform.hospitality.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.hospitality.auth.dto.MeResponse;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.tenant.MembershipRole;
import in.fixna.platform.hospitality.tenant.TenantContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Fully-central /me (Chunk 2): identity from platform.users, scope from TenantContext. */
class MeControllerTest {

    private final UserRepository centralUsers = mock(UserRepository.class);
    private final MeController controller = new MeController(centralUsers, new CurrentUserResolver());

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    private UsernamePasswordAuthenticationToken asUser(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId.toString(), null, List.of());
    }

    @Test
    void returnsProfileFromCentralUserAndTenantScope() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        TenantContext.set(tenantId, userId, MembershipRole.TENANT_OWNER);
        when(centralUsers.findById(userId)).thenReturn(Optional.of(User.builder()
                .id(userId)
                .email("owner@example.com")
                .name("Test Owner")
                .build()));

        var response = controller.me(asUser(userId));

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        MeResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.id()).isEqualTo(userId);
        assertThat(body.email()).isEqualTo("owner@example.com");
        assertThat(body.firstName()).isEqualTo("Test");
        assertThat(body.lastName()).isEqualTo("Owner");
        assertThat(body.tenantId()).isEqualTo(tenantId);
        assertThat(body.role()).isEqualTo("TENANT_OWNER");
    }

    @Test
    void failsNotFoundWhenUserWasDeleted() {
        UUID userId = UUID.randomUUID();
        TenantContext.set(UUID.randomUUID(), userId, MembershipRole.TENANT_VIEWER);
        when(centralUsers.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.me(asUser(userId)))
                .isInstanceOf(FixnaException.class)
                .hasMessageContaining("User no longer exists");
    }
}
