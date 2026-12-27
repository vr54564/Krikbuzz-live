package com.krikbuzz.dto;

import com.krikbuzz.entity.Ball;
import java.time.Instant;

public record BallDto(
        int seq,
        int innings,
        int over,
        int ball,
        boolean legal,
        int runs,
        int extras,
        String extraType,
        boolean wicket,
        String wicketType,
        String batsmanName,
        String bowlerName,
        int totalRuns,
        int totalWickets,
        String oversDisplay,
        double runRate,
        String commentary,
        Instant createdAt
) {
    public static BallDto from(Ball b) {
        return new BallDto(
                b.getSeq(),
                b.getInnings(),
                b.getOverNumber(),
                b.getBallNumber(),
                b.isLegal(),
                b.getRuns(),
                b.getExtras(),
                b.getExtraType().name(),
                b.isWicket(),
                b.getWicketType(),
                b.getBatsmanName(),
                b.getBowlerName(),
                b.getTotalRuns(),
                b.getTotalWickets(),
                b.getOversDisplay(),
                b.getRunRate(),
                b.getCommentary(),
                b.getCreatedAt()
        );
    }
}
