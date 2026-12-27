package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_commentary", indexes = {
        @Index(name = "idx_ai_commentary_match_seq", columnList = "match_id, ball_seq")
})
public class AiCommentary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "ball_seq", nullable = false)
    private int ballSeq;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ball_id", nullable = false)
    private Ball ball;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "commentary_text", nullable = false, length = 500)
    private String commentaryText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public AiCommentary() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public int getBallSeq() { return ballSeq; }
    public void setBallSeq(int ballSeq) { this.ballSeq = ballSeq; }

    public Ball getBall() { return ball; }
    public void setBall(Ball ball) { this.ball = ball; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getCommentaryText() { return commentaryText; }
    public void setCommentaryText(String commentaryText) { this.commentaryText = commentaryText; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
