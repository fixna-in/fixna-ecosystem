package in.fixna.platform.localboost.campaign.dto;

import jakarta.validation.constraints.NotNull;

import in.fixna.platform.localboost.campaign.CampaignStatus;

/** Requested lifecycle transition. Validated against {@link CampaignStatus#canTransitionTo}. */
public record TransitionRequest(@NotNull CampaignStatus to) {}
