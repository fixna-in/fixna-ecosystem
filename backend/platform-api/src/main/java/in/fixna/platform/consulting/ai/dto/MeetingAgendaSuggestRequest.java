package in.fixna.platform.consulting.ai.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record MeetingAgendaSuggestRequest(@NotBlank String title, UUID clientId) {}
