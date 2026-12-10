package in.fixna.platform.identity.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.RequestIdFilter;
import in.fixna.platform.identity.model.CentralIdentityAuditEvent;
import in.fixna.platform.identity.repository.CentralIdentityAuditEventRepository;

/**
 * Persists identity/security audit events (registration, login, logout,
 * tenant creation, invitations, entitlement and role changes).
 *
 * <p>Runs in {@code REQUIRES_NEW} so an audit failure never rolls back the
 * audited operation, and audit failures themselves are swallowed (logged
 * without secrets) so authentication flows cannot be broken by the audit
 * trail. Payloads must never contain passwords, tokens, or personal data.
 */
@Service
public class SecurityAuditService {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityAuditService.class);

    private final CentralIdentityAuditEventRepository events;

    public SecurityAuditService(CentralIdentityAuditEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String eventType, UUID userId, UUID tenantId, String productCode) {
        record(eventType, userId, tenantId, productCode, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String eventType, UUID userId, UUID tenantId, String productCode, String detailJson) {
        try {
            events.save(CentralIdentityAuditEvent.builder()
                    .eventType(eventType)
                    .userId(userId)
                    .tenantId(tenantId)
                    .productCode(productCode)
                    .requestId(MDC.get(RequestIdFilter.REQUEST_ID_ATTRIBUTE))
                    .detail(detailJson)
                    .build());
        } catch (RuntimeException ex) {
            LOG.warn("identity_audit_write_failed eventType={} error={}", eventType, ex.getClass().getSimpleName());
        }
    }
}
