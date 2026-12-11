package in.fixna.platform.consulting.identity.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.consulting.rbac.Role;
import in.fixna.platform.consulting.tenancy.TenantContext;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Fully-central staff /me (Chunk 6): identity from platform.users, scope from TenantContext. */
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
    void returnsProfileFromCentralUserWithinTenantScope() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        TenantContext.set(tenantId, userId, Role.CONSULTANT_ADMIN);
        when(centralUsers.findById(userId)).thenReturn(Optional.of(User.builder()
                .id(userId)
                .email("consultant@example.com")
                .name("Test Consultant")
                .build()));

        MeController.MeResponse body = controller.me(asUser(userId));

        assertThat(body.id()).isEqualTo(userId);
        assertThat(body.email()).isEqualTo("consultant@example.com");
        assertThat(body.firstName()).isEqualTo("Test");
        assertThat(body.lastName()).isEqualTo("Consultant");
    }

    @Test
    void failsNotFoundWhenUserWasDeleted() {
        UUID userId = UUID.randomUUID();
        TenantContext.set(UUID.randomUUID(), userId, Role.CONSULTANT);
        when(centralUsers.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.me(asUser(userId)))
                .isInstanceOf(FixnaException.class)
                .hasMessageContaining("User no longer exists");
    }

    @Test
    void failsClosedWithoutTenantScope() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> controller.me(asUser(userId)))
                .isInstanceOf(FixnaException.class)
                .hasMessageContaining("Tenant context is not available");
    }
}
