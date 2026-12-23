package com.krikbuzz.backend.prediction;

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
        name = "predictions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "match_id", "innings", "over_number"})
)
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    private int innings;

    @Column(name = "over_number")
    private int overNumber;

    @Column(nullable = false)
    private String bucket;

    private Integer points;
    private Instant createdAt = Instant.now();

    protected Prediction() {
    }

    public Prediction(Long uid, String mid, int innings, int over, String bucket) {
        this.userId = uid;
        this.matchId = mid;
        this.innings = innings;
        this.overNumber = over;
        this.bucket = bucket;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getMatchId() {
        return matchId;
    }

    public int getInnings() {
        return innings;
    }

    public int getOverNumber() {
        return overNumber;
    }

    public String getBucket() {
        return bucket;
    }

    public Integer getPoints() {
        return points;
    }

    public void score(int p) {
        points = p;
    }
}
