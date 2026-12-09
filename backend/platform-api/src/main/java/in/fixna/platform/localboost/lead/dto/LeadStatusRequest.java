package in.fixna.platform.localboost.lead.dto;

import in.fixna.platform.localboost.lead.LeadStatus;
import jakarta.validation.constraints.NotNull;

/** Funnel transition payload. */
public record LeadStatusRequest(@NotNull LeadStatus status) {}
