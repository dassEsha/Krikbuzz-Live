package com.krikbuzz.backend.ball;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(
        name = "ball_deliveries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "seq"})
)
public class BallDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(nullable = false)
    private long seq;

    private int innings;
    private int overNumber;
    private int ballInOver;
    private int batsmanRuns;
    private int extras;
    private int totalRuns;
    private boolean wicket;
    private boolean legal;
    private String dismissal;
    private String commentary;
    private Instant createdAt = Instant.now();

    protected BallDelivery() {
    }

    public BallDelivery(
            String matchId,
            long seq,
            int innings,
            int overNumber,
            int ballInOver,
            int batsmanRuns,
            int extras,
            boolean wicket,
            boolean legal,
            String dismissal
    ) {
        this.matchId = matchId;
        this.seq = seq;
        this.innings = innings;
        this.overNumber = overNumber;
        this.ballInOver = ballInOver;
        this.batsmanRuns = batsmanRuns;
        this.extras = extras;
        this.totalRuns = batsmanRuns + extras;
        this.wicket = wicket;
        this.legal = legal;
        this.dismissal = dismissal;
    }

    public Long getId() {
        return id;
    }

    public String getMatchId() {
        return matchId;
    }

    public long getSeq() {
        return seq;
    }

    public int getInnings() {
        return innings;
    }

    public int getOverNumber() {
        return overNumber;
    }

    public int getBallInOver() {
        return ballInOver;
    }

    public int getBatsmanRuns() {
        return batsmanRuns;
    }

    public int getExtras() {
        return extras;
    }

    public int getTotalRuns() {
        return totalRuns;
    }

    public boolean isWicket() {
        return wicket;
    }

    public boolean isLegal() {
        return legal;
    }

    public String getDismissal() {
        return dismissal;
    }

    public String getCommentary() {
        return commentary;
    }

    public void setCommentary(String c) {
        commentary = c;
    }
}
