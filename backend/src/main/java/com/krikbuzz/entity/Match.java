package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {

    public enum MatchStatus {
        UPCOMING, LIVE, COMPLETED
    }

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 20)
    private String format = "T20";

    @Column(nullable = false, length = 150)
    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchStatus status = MatchStatus.LIVE;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team1_id", nullable = false)
    private Team team1;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team2_id", nullable = false)
    private Team team2;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "batting_team_id", nullable = false)
    private Team battingTeam;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bowling_team_id", nullable = false)
    private Team bowlingTeam;

    @Column(name = "current_innings", nullable = false)
    private int currentInnings = 1;

    @Column(name = "total_overs", nullable = false)
    private int totalOvers = 5;

    @Column(name = "team1_runs", nullable = false)
    private int team1Runs = 0;

    @Column(name = "team1_wickets", nullable = false)
    private int team1Wickets = 0;

    @Column(name = "team1_legal_balls", nullable = false)
    private int team1LegalBalls = 0;

    @Column(name = "team2_runs", nullable = false)
    private int team2Runs = 0;

    @Column(name = "team2_wickets", nullable = false)
    private int team2Wickets = 0;

    @Column(name = "team2_legal_balls", nullable = false)
    private int team2LegalBalls = 0;

    @Column(name = "target_score")
    private Integer targetScore;

    @Column(name = "current_striker_name", length = 100)
    private String currentStrikerName;

    @Column(name = "current_non_striker_name", length = 100)
    private String currentNonStrikerName;

    @Column(name = "current_bowler_name", length = 100)
    private String currentBowlerName;

    @Column(name = "last_seq", nullable = false)
    private int lastSeq = 0;

    @Column(name = "simulation_active", nullable = false)
    private boolean simulationActive = false;

    @Column(name = "result_summary", length = 255)
    private String resultSummary;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Match() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public MatchStatus getStatus() { return status; }
    public void setStatus(MatchStatus status) { this.status = status; }

    public Team getTeam1() { return team1; }
    public void setTeam1(Team team1) { this.team1 = team1; }

    public Team getTeam2() { return team2; }
    public void setTeam2(Team team2) { this.team2 = team2; }

    public Team getBattingTeam() { return battingTeam; }
    public void setBattingTeam(Team battingTeam) { this.battingTeam = battingTeam; }

    public Team getBowlingTeam() { return bowlingTeam; }
    public void setBowlingTeam(Team bowlingTeam) { this.bowlingTeam = bowlingTeam; }

    public int getCurrentInnings() { return currentInnings; }
    public void setCurrentInnings(int currentInnings) { this.currentInnings = currentInnings; }

    public int getTotalOvers() { return totalOvers; }
    public void setTotalOvers(int totalOvers) { this.totalOvers = totalOvers; }

    public int getTeam1Runs() { return team1Runs; }
    public void setTeam1Runs(int team1Runs) { this.team1Runs = team1Runs; }

    public int getTeam1Wickets() { return team1Wickets; }
    public void setTeam1Wickets(int team1Wickets) { this.team1Wickets = team1Wickets; }

    public int getTeam1LegalBalls() { return team1LegalBalls; }
    public void setTeam1LegalBalls(int team1LegalBalls) { this.team1LegalBalls = team1LegalBalls; }

    public int getTeam2Runs() { return team2Runs; }
    public void setTeam2Runs(int team2Runs) { this.team2Runs = team2Runs; }

    public int getTeam2Wickets() { return team2Wickets; }
    public void setTeam2Wickets(int team2Wickets) { this.team2Wickets = team2Wickets; }

    public int getTeam2LegalBalls() { return team2LegalBalls; }
    public void setTeam2LegalBalls(int team2LegalBalls) { this.team2LegalBalls = team2LegalBalls; }

    public Integer getTargetScore() { return targetScore; }
    public void setTargetScore(Integer targetScore) { this.targetScore = targetScore; }

    public String getCurrentStrikerName() { return currentStrikerName; }
    public void setCurrentStrikerName(String currentStrikerName) { this.currentStrikerName = currentStrikerName; }

    public String getCurrentNonStrikerName() { return currentNonStrikerName; }
    public void setCurrentNonStrikerName(String currentNonStrikerName) { this.currentNonStrikerName = currentNonStrikerName; }

    public String getCurrentBowlerName() { return currentBowlerName; }
    public void setCurrentBowlerName(String currentBowlerName) { this.currentBowlerName = currentBowlerName; }

    public int getLastSeq() { return lastSeq; }
    public void setLastSeq(int lastSeq) { this.lastSeq = lastSeq; }

    public boolean isSimulationActive() { return simulationActive; }
    public void setSimulationActive(boolean simulationActive) { this.simulationActive = simulationActive; }

    public String getResultSummary() { return resultSummary; }
    public void setResultSummary(String resultSummary) { this.resultSummary = resultSummary; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
