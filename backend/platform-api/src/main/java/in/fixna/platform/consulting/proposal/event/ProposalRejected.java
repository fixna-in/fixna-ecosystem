package in.fixna.platform.consulting.proposal.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import in.fixna.platform.consulting.event.DomainEvent;

public record ProposalRejected(UUID proposalId, UUID tenantId, OffsetDateTime occurredAt) implements DomainEvent {

    public ProposalRejected(UUID proposalId, UUID tenantId) {
        this(proposalId, tenantId, OffsetDateTime.now());
    }

    @Override
    public String eventName() {
        return "proposal.rejected";
    }

    @Override
    public UUID tenantId() {
        return tenantId;
    }

    @Override
    public OffsetDateTime occurredAt() {
        return occurredAt;
    }
}
