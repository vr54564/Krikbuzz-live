package com.krikbuzz.dto;

import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Team;
import java.time.Instant;

public record MatchDto(
        String id,
        String title,
        String format,
        String venue,
        String status,
        TeamDto team1,
        TeamDto team2,
        TeamDto battingTeam,
        TeamDto bowlingTeam,
        int currentInnings,
        int totalOvers,
        int team1Runs,
        int team1Wickets,
        String team1Overs,
        int team2Runs,
        int team2Wickets,
        String team2Overs,
        int totalRuns,
        int wickets,
        String overs,
        double runRate,
        Integer targetScore,
        Double requiredRunRate,
        String currentBatsman,
        String currentNonStriker,
        String currentBowler,
        int currentOverNumber,
        int lastSeq,
        boolean simulationActive,
        String resultSummary,
        Instant updatedAt
) {
    public record TeamDto(Long id, String name, String shortName, String logoUrl, String primaryColor) {
        public static TeamDto from(Team t) {
            return new TeamDto(t.getId(), t.getName(), t.getShortName(), t.getLogoUrl(), t.getPrimaryColor());
        }
    }

    public static String formatOvers(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public static double calcRunRate(int runs, int legalBalls) {
        if (legalBalls <= 0) return 0.0;
        return Math.round((runs * 6.0 / legalBalls) * 100.0) / 100.0;
    }

    public static MatchDto from(Match m) {
        boolean inn2 = m.getCurrentInnings() == 2;
        int runs = inn2 ? m.getTeam2Runs() : m.getTeam1Runs();
        int wickets = inn2 ? m.getTeam2Wickets() : m.getTeam1Wickets();
        int legalBalls = inn2 ? m.getTeam2LegalBalls() : m.getTeam1LegalBalls();

        Double rrr = null;
        if (inn2 && m.getTargetScore() != null) {
            int remainingBalls = Math.max(0, m.getTotalOvers() * 6 - legalBalls);
            int runsNeeded = Math.max(0, m.getTargetScore() - runs);
            if (remainingBalls > 0) {
                rrr = Math.round((runsNeeded * 6.0 / remainingBalls) * 100.0) / 100.0;
            } else {
                rrr = runsNeeded > 0 ? 99.99 : 0.0;
            }
        }

        int currentOverNum = Math.min(m.getTotalOvers(), (legalBalls / 6) + 1);

        return new MatchDto(
                m.getId(),
                m.getTitle(),
                m.getFormat(),
                m.getVenue(),
                m.getStatus().name(),
                TeamDto.from(m.getTeam1()),
                TeamDto.from(m.getTeam2()),
                TeamDto.from(m.getBattingTeam()),
                TeamDto.from(m.getBowlingTeam()),
                m.getCurrentInnings(),
                m.getTotalOvers(),
                m.getTeam1Runs(),
                m.getTeam1Wickets(),
                formatOvers(m.getTeam1LegalBalls()),
                m.getTeam2Runs(),
                m.getTeam2Wickets(),
                formatOvers(m.getTeam2LegalBalls()),
                runs,
                wickets,
                formatOvers(legalBalls),
                calcRunRate(runs, legalBalls),
                m.getTargetScore(),
                rrr,
                m.getCurrentStrikerName(),
                m.getCurrentNonStrikerName(),
                m.getCurrentBowlerName(),
                currentOverNum,
                m.getLastSeq(),
                m.isSimulationActive(),
                m.getResultSummary(),
                m.getUpdatedAt()
        );
    }
}
