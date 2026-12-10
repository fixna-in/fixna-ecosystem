package in.fixna.platform.localboost.auth;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.identity.auth.JwtProperties;
import in.fixna.platform.localboost.auth.dto.AuthResponse;
import in.fixna.platform.localboost.auth.dto.LoginRequest;
import in.fixna.platform.localboost.auth.dto.RegisterRequest;
import in.fixna.platform.localboost.common.audit.AuditEvent;
import in.fixna.platform.localboost.common.audit.AuditPublisher;
import in.fixna.platform.common.logging.LoggingConstants;
import in.fixna.platform.common.logging.LoggingContext;
import in.fixna.platform.common.logging.SensitiveDataMasker;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.tenant.MembershipRole;
import in.fixna.platform.localboost.tenant.Tenant;
import in.fixna.platform.localboost.tenant.TenantMembership;
import in.fixna.platform.localboost.tenant.TenantMembershipRepository;
import in.fixna.platform.localboost.tenant.TenantRepository;
import in.fixna.platform.localboost.tenant.TenantType;
import in.fixna.platform.localboost.user.User;
import in.fixna.platform.localboost.user.UserRepository;

/**
 * Authentication application service. Owns register/login/refresh/logout.
 * Tenant membership is the only source of tenant access; tokens carry the
 * server-resolved tenant/role claims.
 */
@Service
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final TenantRepository tenants;
    private final TenantMembershipRepository memberships;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;
    private final JwtProperties jwtProperties;
    private final AuditPublisher audit;

    public AuthService(
            UserRepository users,
            TenantRepository tenants,
            TenantMembershipRepository memberships,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtService jwt,
            JwtProperties jwtProperties,
            AuditPublisher audit) {
        this.users = users;
        this.tenants = tenants;
        this.memberships = memberships;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
        this.jwtProperties = jwtProperties;
        this.audit = audit;
    }

    /** US-001/US-002: register user + SMB tenant + owner membership atomically. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.normalizedEmail();
        if (users.existsByEmail(email)) {
            LOG.warn("Registration rejected reason=EMAIL_TAKEN userIdentifierHash={}",
                    SensitiveDataMasker.userIdentifierHash(email));
            throw new FixnaException("EMAIL_TAKEN", HttpStatus.CONFLICT, "Email is already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        users.save(user);

        Tenant tenant = new Tenant();
        tenant.setName(request.tenantName().trim());
        tenant.setTenantType(TenantType.SMB);
        tenants.save(tenant);

        TenantMembership membership = new TenantMembership();
        membership.setTenantId(tenant.getId());
        membership.setUserId(user.getId());
        membership.setRole(MembershipRole.TENANT_OWNER);
        memberships.save(membership);

        audit.publish(new AuditEvent(
                "auth.registered", tenant.getId(), user.getId(), "user", user.getId().toString(),
                Map.of("tenant", tenant.getId().toString()), null));
        LoggingContext.putOperation(LoggingConstants.AUTH_LOGIN);
        LoggingContext.putTenantAndUser(tenant.getId(), user.getId());
        LOG.info("User registered tenantId={} userId={}", tenant.getId(), user.getId());
        return issueTokens(user.getId(), tenant.getId(), MembershipRole.TENANT_OWNER);
    }

    /** Login: verifies credentials, selects tenant server-side from memberships. */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String loginHash = SensitiveDataMasker.userIdentifierHash(request.normalizedEmail());
        User user = users.findByEmail(request.normalizedEmail())
                .orElseThrow(() -> {
                    LOG.warn("Authentication failed reason=INVALID_CREDENTIALS userIdentifierHash={}", loginHash);
                    return new FixnaException(
                            "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED, "Invalid email or password");
                });
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            LOG.warn("Authentication failed reason=INVALID_CREDENTIALS userIdentifierHash={}", loginHash);
            throw new FixnaException(
                    "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        // Never trust a client-supplied tenant: earliest membership wins,
        // preferring an OWNER grant so a fresh registrant lands in context.
        java.util.List<TenantMembership> owned =
                new java.util.ArrayList<>(memberships.findByUserId(user.getId()));
        owned.sort((a, b) -> {
            boolean aOwner = a.getRole() == MembershipRole.TENANT_OWNER;
            boolean bOwner = b.getRole() == MembershipRole.TENANT_OWNER;
            if (aOwner && !bOwner) {
                return -1;
            }
            if (bOwner && !aOwner) {
                return 1;
            }
            return a.getCreatedAt().compareTo(b.getCreatedAt());
        });
        if (owned.isEmpty()) {
            throw new FixnaException("NO_MEMBERSHIP", HttpStatus.FORBIDDEN, "User has no tenant membership");
        }
        TenantMembership selected = owned.get(0);
        LoggingContext.putOperation(LoggingConstants.AUTH_LOGIN);
        LoggingContext.putTenantAndUser(selected.getTenantId(), user.getId());
        LOG.info("Authentication succeeded tenantId={} userId={}", selected.getTenantId(), user.getId());
        audit.publish(new AuditEvent(
                "auth.login", selected.getTenantId(), user.getId(), "user", user.getId().toString(),
                Map.of(), null));
        return issueTokens(user.getId(), selected.getTenantId(), selected.getRole());
    }

    /** Refresh: validates stored hash, rotates (single-use), re-checks membership. */
    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        JwtService.VerifiedToken verified;
        try {
            verified = jwt.verify(rawRefreshToken, "refresh");
        } catch (InvalidTokenException ex) {
            throw new FixnaException(
                    "INVALID_REFRESH_TOKEN", HttpStatus.UNAUTHORIZED, "Refresh token is invalid", ex);
        }
        RefreshToken stored = refreshTokens
                .findByTokenHashAndRevokedFalse(RefreshToken.hash(rawRefreshToken))
                .orElseThrow(() -> new FixnaException(
                        "INVALID_REFRESH_TOKEN", HttpStatus.UNAUTHORIZED, "Refresh token is invalid"));
        if (stored.getExpiresAt().isBefore(java.time.OffsetDateTime.now())) {
            throw new FixnaException(
                    "INVALID_REFRESH_TOKEN", HttpStatus.UNAUTHORIZED, "Refresh token is expired");
        }
        if (!stored.getUserId().equals(verified.userId())) {
            throw new FixnaException(
                    "INVALID_REFRESH_TOKEN", HttpStatus.UNAUTHORIZED, "Refresh token is invalid");
        }
        TenantMembership membership = memberships
                .findByTenantIdAndUserId(stored.getTenantId(), stored.getUserId())
                .orElseThrow(() -> new FixnaException(
                        "NO_MEMBERSHIP", HttpStatus.FORBIDDEN, "Membership was revoked"));
        // Single-use rotation: revoke the presented token before issuing the next.
        stored.setRevoked(true);
        refreshTokens.save(stored);
        return issueTokens(stored.getUserId(), stored.getTenantId(), membership.getRole());
    }

    /** Logout: revokes all refresh tokens for the user (all devices). */
    @Transactional
    public void logout(UUID userId, UUID tenantId) {
        refreshTokens.revokeAllForUser(userId);
        LoggingContext.putOperation(LoggingConstants.AUTH_LOGOUT);
        LOG.info("Logout completed tenantId={} userId={}", tenantId, userId);
        audit.publish(new AuditEvent(
                "auth.logout", tenantId, userId, "user", userId.toString(), Map.of(), null));
    }

    /**
     * Session-exchange bridge (Phase C, approved option (i)+(iii)): the caller
     * has already been centrally authenticated (FIXNA_SESSION) and entitlement-
     * checked by {@code CentralSessionExchangeService}. Lazily link the module
     * user row by email, resolve (or provision) the module tenant membership,
     * then mint the normal LocalBoost credential pair. Module password login
     * is untouched; linked rows carry an unguessable credential-less hash.
     */
    @Transactional
    public AuthResponse exchangeFromCentral(String email, String displayName,
                                            String tenantName, String centralHighestRole) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(normalizedEmail).orElseGet(() -> {
            User linked = new User();
            linked.setEmail(normalizedEmail);
            linked.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            if (displayName != null && !displayName.isBlank()) {
                String[] parts = displayName.trim().split("\\s+", 2);
                linked.setFirstName(parts[0]);
                linked.setLastName(parts.length > 1 ? parts[1] : null);
            }
            return users.save(linked);
        });

        List<TenantMembership> owned =
                new java.util.ArrayList<>(memberships.findByUserId(user.getId()));
        TenantMembership selected;
        if (!owned.isEmpty()) {
            // Mirror login(): earliest membership, OWNER preferred.
            owned.sort((a, b) -> {
                boolean aOwner = a.getRole() == MembershipRole.TENANT_OWNER;
                boolean bOwner = b.getRole() == MembershipRole.TENANT_OWNER;
                if (aOwner && !bOwner) return -1;
                if (bOwner && !aOwner) return 1;
                return a.getCreatedAt().compareTo(b.getCreatedAt());
            });
            selected = owned.get(0);
        } else {
            Tenant tenant = new Tenant();
            tenant.setName(tenantName == null || tenantName.isBlank() ? "LocalBoost Workspace" : tenantName.trim());
            tenant.setTenantType(TenantType.SMB);
            tenants.save(tenant);
            selected = new TenantMembership();
            selected.setTenantId(tenant.getId());
            selected.setUserId(user.getId());
            selected.setRole(mapCentralRole(centralHighestRole));
            memberships.save(selected);
        }

        LoggingContext.putOperation(LoggingConstants.AUTH_LOGIN);
        LoggingContext.putTenantAndUser(selected.getTenantId(), user.getId());
        LOG.info("Central session exchanged tenantId={} userId={}", selected.getTenantId(), user.getId());
        audit.publish(new AuditEvent(
                "auth.session_exchange", selected.getTenantId(), user.getId(), "user", user.getId().toString(),
                Map.of(), null));
        return issueTokens(user.getId(), selected.getTenantId(), selected.getRole());
    }

    /** Central role vocabulary → LocalBoost membership role (least privilege that preserves intent). */
    static MembershipRole mapCentralRole(String centralHighestRole) {
        String role = centralHighestRole == null ? "" : centralHighestRole.trim().toUpperCase(Locale.ROOT);
        return switch (role) {
            case "OWNER" -> MembershipRole.TENANT_OWNER;
            case "ADMIN" -> MembershipRole.TENANT_ADMIN;
            case "VIEWER" -> MembershipRole.TENANT_VIEWER;
            default -> MembershipRole.TENANT_MARKETING_USER;
        };
    }

    private AuthResponse issueTokens(UUID userId, UUID tenantId, MembershipRole role) {
        String access = jwt.issueAccess(userId, tenantId, role.name());
        String refresh = jwt.issueRefresh(userId, tenantId);
        RefreshToken record = new RefreshToken();
        record.setUserId(userId);
        record.setTenantId(tenantId);
        record.setTokenHash(RefreshToken.hash(refresh));
        record.setExpiresAt(java.time.OffsetDateTime.now().plus(jwtProperties.refreshTtl()));
        record.setRevoked(false);
        refreshTokens.save(record);
        return AuthResponse.bearer(
                access, refresh, jwtProperties.accessTtl().toSeconds(), userId, tenantId, role.name());
    }
}
