package com.krikbuzz.dto;

import com.krikbuzz.entity.Prediction;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;

public class PredictionDtos {

    public record PredictionRequest(
            @Min(1) int innings,
            @Min(1) int over,
            @NotBlank @Pattern(regexp = "^(0-5|6-10|11\\+)$", message = "bucket must be 0-5, 6-10, or 11+") String bucket
    ) {}

    public record PredictionResponse(
            Long id,
            String matchId,
            Long userId,
            String userName,
            int innings,
            int over,
            String bucket,
            Integer actualRuns,
            Integer pointsAwarded,
            boolean scored,
            Instant createdAt
    ) {
        public static PredictionResponse from(Prediction p) {
            return new PredictionResponse(
                    p.getId(),
                    p.getMatch().getId(),
                    p.getUser().getId(),
                    p.getUser().getName(),
                    p.getInnings(),
                    p.getOverNumber(),
                    p.getBucket(),
                    p.getActualRuns(),
                    p.getPointsAwarded(),
                    p.isScored(),
                    p.getCreatedAt()
            );
        }
    }

    public record LeaderboardEntryDto(
            int rank,
            Long userId,
            String userName,
            int totalPoints,
            int correctPredictions,
            int totalPredictions
    ) {}
}
