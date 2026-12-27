package com.krikbuzz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AdminDtos {
    public record CreateMatchRequest(
            @NotBlank String id,
            @NotBlank String title,
            @NotBlank String venue,
            @NotNull Long team1Id,
            @NotNull Long team2Id,
            @Min(2) @Max(50) int totalOvers,
            boolean simulationActive
    ) {}

    public record SimulateRequest(
            String action // "start", "stop", "step", "reset"
    ) {}
}
