package in.fixna.platform.consulting.ai.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record ProposalSuggestRequest(@NotNull UUID clientId, String topic) {}
