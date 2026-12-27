package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "balls", uniqueConstraints = {
        @UniqueConstraint(name = "uk_balls_match_seq", columnNames = {"match_id", "seq"})
}, indexes = {
        @Index(name = "idx_balls_match_seq", columnList = "match_id, seq"),
        @Index(name = "idx_balls_match_innings_over", columnList = "match_id, innings, over_number")
})
public class Ball {

    public enum ExtraType {
        NONE, WIDE, NO_BALL, BYE, LEG_BYE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(nullable = false)
    private int seq;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_number", nullable = false)
    private int ballNumber;

    @Column(name = "is_legal", nullable = false)
    private boolean legal = true;

    @Column(nullable = false)
    private int runs;

    @Column(nullable = false)
    private int extras;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", nullable = false, length = 20)
    private ExtraType extraType = ExtraType.NONE;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket = false;

    @Column(name = "wicket_type", length = 30)
    private String wicketType;

    @Column(name = "batsman_name", nullable = false, length = 100)
    private String batsmanName;

    @Column(name = "bowler_name", nullable = false, length = 100)
    private String bowlerName;

    @Column(name = "total_runs", nullable = false)
    private int totalRuns;

    @Column(name = "total_wickets", nullable = false)
    private int totalWickets;

    @Column(name = "overs_display", nullable = false, length = 16)
    private String oversDisplay;

    @Column(name = "run_rate", nullable = false)
    private double runRate;

    @Column(nullable = false, length = 500)
    private String commentary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Ball() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }

    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }

    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }

    public int getBallNumber() { return ballNumber; }
    public void setBallNumber(int ballNumber) { this.ballNumber = ballNumber; }

    public boolean isLegal() { return legal; }
    public void setLegal(boolean legal) { this.legal = legal; }

    public int getRuns() { return runs; }
    public void setRuns(int runs) { this.runs = runs; }

    public int getExtras() { return extras; }
    public void setExtras(int extras) { this.extras = extras; }

    public ExtraType getExtraType() { return extraType; }
    public void setExtraType(ExtraType extraType) { this.extraType = extraType; }

    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }

    public String getWicketType() { return wicketType; }
    public void setWicketType(String wicketType) { this.wicketType = wicketType; }

    public String getBatsmanName() { return batsmanName; }
    public void setBatsmanName(String batsmanName) { this.batsmanName = batsmanName; }

    public String getBowlerName() { return bowlerName; }
    public void setBowlerName(String bowlerName) { this.bowlerName = bowlerName; }

    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }

    public int getTotalWickets() { return totalWickets; }
    public void setTotalWickets(int totalWickets) { this.totalWickets = totalWickets; }

    public String getOversDisplay() { return oversDisplay; }
    public void setOversDisplay(String oversDisplay) { this.oversDisplay = oversDisplay; }

    public double getRunRate() { return runRate; }
    public void setRunRate(double runRate) { this.runRate = runRate; }

    public String getCommentary() { return commentary; }
    public void setCommentary(String commentary) { this.commentary = commentary; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
